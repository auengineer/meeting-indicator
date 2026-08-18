package com.anvil.meetingindicator.data

import android.os.SystemClock
import android.util.Log
import com.anvil.meetingindicator.data.dto.DeviceInfoDto
import com.anvil.meetingindicator.data.dto.DeviceStateDto
import com.anvil.meetingindicator.data.dto.StatePatch
import com.anvil.meetingindicator.model.ConnectionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Single source of truth for the connected device's state.
 *
 * - Polls GET /api/state every [POLL_INTERVAL_MS] while [bind] is active.
 * - Exposes `state` / `info` / `connection` flows the UI collects.
 * - Optimistic writes: [update] applies the patch locally first, sends the
 *   PUT, then either accepts the server's response or rolls back on failure.
 * - Serializes writes against polling with a mutex so concurrent updates
 *   don't fight over `_state`.
 */
class StateRepository(
    private val hostStore: HostStore,
) {
    private val _state = MutableStateFlow<DeviceStateDto?>(null)
    val state: StateFlow<DeviceStateDto?> = _state.asStateFlow()

    private val _info = MutableStateFlow<DeviceInfoDto?>(null)
    val info: StateFlow<DeviceInfoDto?> = _info.asStateFlow()

    private val _connection = MutableStateFlow(ConnectionState.Connecting)
    val connection: StateFlow<ConnectionState> = _connection.asStateFlow()

    private var api: DeviceApi? = null
    private val writeMutex = Mutex()
    private var lastSuccessMs: Long = 0L
    private var hostBoundAtMs: Long = 0L

    /**
     * Start watching the [HostStore] and polling whenever a host is set.
     * Should be called from a lifecycle-scoped coroutine so polling pauses
     * when the app is backgrounded.
     *
     * Uses `collectLatest` so a host change (e.g. user re-paired) cancels
     * the in-flight poll loop and starts a new one against the new host.
     */
    fun bind(scope: CoroutineScope): Job = scope.launch {
        hostStore.host
            .combine(hostStore.port) { host, port -> host to (port ?: 80) }
            .distinctUntilChanged()
            .collectLatest { (host, port) ->
                if (host.isNullOrEmpty()) {
                    api = null
                    _state.value = null
                    _info.value = null
                    _connection.value = ConnectionState.Connecting
                    return@collectLatest
                }
                Log.i(TAG, "bind: host=$host port=$port")
                api = RetrofitFactory.build(host, port)
                _connection.value = ConnectionState.Connecting
                hostBoundAtMs = SystemClock.elapsedRealtime()
                lastSuccessMs = 0L
                // One-off /api/info fetch — it doesn't change often.
                try {
                    val resp = api?.getInfo()
                    if (resp?.isSuccessful == true) {
                        _info.value = resp.body()
                    } else {
                        Log.w(TAG, "getInfo non-2xx: code=${resp?.code()}")
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "getInfo threw: ${e.javaClass.simpleName}: ${e.message}")
                }
                pollLoop()
            }
    }

    private suspend fun pollLoop() {
        while (currentCoroutineContext().isActive) {
            val api = this.api ?: return
            if (!writeMutex.tryLock()) {
                // A write is in flight — yield to it and re-check next tick.
                delay(POLL_INTERVAL_MS)
                continue
            }
            try {
                val resp = try {
                    api.getState()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "poll getState threw: ${e.javaClass.simpleName}: ${e.message}")
                    null
                }
                if (resp != null && resp.isSuccessful) {
                    resp.body()?.let { dto ->
                        // Don't clobber a newer optimistic value.
                        val current = _state.value
                        if (current == null || dto.updatedAt >= current.updatedAt) {
                            _state.value = dto
                        }
                    }
                    onSuccess()
                } else {
                    if (resp != null) {
                        Log.w(TAG, "poll getState non-2xx: code=${resp.code()}")
                    }
                    onFailure()
                }
            } catch (e: CancellationException) {
                writeMutex.unlock()
                throw e
            } finally {
                if (writeMutex.isLocked) writeMutex.unlock()
            }
            delay(POLL_INTERVAL_MS)
        }
    }

    private fun onSuccess() {
        lastSuccessMs = SystemClock.elapsedRealtime()
        _connection.value = ConnectionState.Connected
    }

    private fun onFailure() {
        // Stay in Connecting (the initial state) until enough time has
        // elapsed since either the last success OR the host being bound.
        // Without this, the very first failed poll after re-pair flips us
        // straight to Offline before the device has a chance to respond.
        val baseline = if (lastSuccessMs > 0L) lastSuccessMs else hostBoundAtMs
        if (baseline > 0L && SystemClock.elapsedRealtime() - baseline > OFFLINE_THRESHOLD_MS) {
            _connection.value = ConnectionState.Offline
        }
    }

    /**
     * Send a partial update. Applies the patch optimistically, sends PUT,
     * then either commits the server response or rolls back.
     *
     * Returns true on success, false on any failure (caller can surface a
     * toast / shake the button / etc.).
     */
    suspend fun update(patch: StatePatch): Boolean = writeMutex.withLock {
        val api = this.api ?: return false
        val previous = _state.value
        if (previous != null) {
            _state.value = previous.applyPatch(patch)
        }
        try {
            val resp = api.putState(patch)
            if (resp.isSuccessful) {
                resp.body()?.let { _state.value = it }
                onSuccess()
                return true
            }
            Log.w(TAG, "putState non-2xx: code=${resp.code()} body=${resp.errorBody()?.string()}")
        } catch (e: Exception) {
            Log.w(TAG, "putState threw: ${e.javaClass.simpleName}: ${e.message}")
        }
        _state.value = previous
        onFailure()
        return false
    }

    /** Convenience for the common case. */
    suspend fun setMode(mode: com.anvil.meetingindicator.model.Mode): Boolean =
        update(StatePatch(mode = mode.wire))

    /**
     * Force a single /api/state fetch (e.g. user tapped Reconnect). Doesn't
     * disturb the polling cadence. Returns true on success.
     */
    suspend fun refresh(): Boolean = writeMutex.withLock {
        val api = this.api ?: return false
        try {
            val resp = api.getState()
            if (resp.isSuccessful) {
                resp.body()?.let { _state.value = it }
                onSuccess()
                return true
            }
            Log.w(TAG, "refresh non-2xx: code=${resp.code()}")
        } catch (e: Exception) {
            Log.w(TAG, "refresh threw: ${e.javaClass.simpleName}: ${e.message}")
        }
        onFailure()
        return false
    }

    /**
     * Wait until the [HostStore] settles to a stable value. Useful at boot
     * before the UI starts collecting from this repo.
     */
    suspend fun awaitHostStoreReady() {
        hostStore.host.first()
    }

    companion object {
        private const val TAG = "AnvilRepo"
        private const val POLL_INTERVAL_MS = 1500L
        private const val OFFLINE_THRESHOLD_MS = 5_000L
    }
}
