package com.anvil.meetingindicator.ui.screens.discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.anvil.meetingindicator.MeetingIndicatorApp
import com.anvil.meetingindicator.data.HostStore
import com.anvil.meetingindicator.discovery.DeviceDiscovery
import com.anvil.meetingindicator.discovery.ScanEvent
import com.anvil.meetingindicator.model.DiscoveredDevice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

sealed interface DiscoveryUiState {
    data object Scanning : DiscoveryUiState
    data class Found(val devices: List<DiscoveredDevice>) : DiscoveryUiState
    data object NotFound : DiscoveryUiState
    data class ManualEntry(val input: String, val error: String?) : DiscoveryUiState
    /** Terminal — signals to the navigation host that we're done here. */
    data object Connected : DiscoveryUiState
}

class DiscoveryViewModel(
    private val discovery: DeviceDiscovery,
    private val hostStore: HostStore,
) : ViewModel() {

    private val _state = MutableStateFlow<DiscoveryUiState>(DiscoveryUiState.Scanning)
    val state: StateFlow<DiscoveryUiState> = _state.asStateFlow()

    private var scanJob: Job? = null

    init { startScan() }

    fun startScan() {
        scanJob?.cancel()
        _state.value = DiscoveryUiState.Scanning
        val found = mutableListOf<DiscoveredDevice>()
        scanJob = viewModelScope.launch {
            try {
                withTimeoutOrNull(SCAN_TIMEOUT_MS) {
                    discovery.discover().collect { event ->
                        if (event is ScanEvent.Resolved) {
                            val device = event.device
                            if (found.none { it.host == device.host }) {
                                found.add(device)
                                _state.value = DiscoveryUiState.Found(found.toList())
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Discovery errors fall through to NotFound — the user can
                // retry or jump to manual entry.
            }
            if (_state.value is DiscoveryUiState.Scanning) {
                _state.value = DiscoveryUiState.NotFound
            }
        }
    }

    fun showManualEntry() {
        scanJob?.cancel()
        _state.value = DiscoveryUiState.ManualEntry(input = "", error = null)
    }

    fun updateManualInput(input: String) {
        val current = _state.value
        if (current is DiscoveryUiState.ManualEntry) {
            _state.value = current.copy(input = input, error = null)
        }
    }

    fun connectManual() {
        val current = _state.value as? DiscoveryUiState.ManualEntry ?: return
        val host = current.input.trim()
        val error = validateHost(host)
        if (error != null) {
            _state.value = current.copy(error = error)
            return
        }
        viewModelScope.launch {
            hostStore.save(host = host)
            _state.value = DiscoveryUiState.Connected
        }
    }

    fun connectTo(device: DiscoveredDevice) {
        viewModelScope.launch {
            hostStore.save(host = device.host, port = device.port)
            _state.value = DiscoveryUiState.Connected
        }
    }

    private fun validateHost(host: String): String? = when {
        host.isEmpty() -> "enter an IP or hostname"
        host.any { it.isWhitespace() } -> "no spaces"
        host.length > 253 -> "too long"
        else -> null
    }

    companion object {
        private const val SCAN_TIMEOUT_MS = 6_000L

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as MeetingIndicatorApp
                DiscoveryViewModel(
                    discovery = app.discovery,
                    hostStore = app.hostStore,
                )
            }
        }
    }
}
