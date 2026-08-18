package com.anvil.meetingindicator

import android.app.Application
import com.anvil.meetingindicator.data.HostStore
import com.anvil.meetingindicator.data.StateRepository
import com.anvil.meetingindicator.discovery.DeviceDiscovery

class MeetingIndicatorApp : Application() {

    // Lazy singletons. Manual DI keeps things simple and the dependency graph
    // visible in one place — when this list outgrows ~5 entries, reach for Hilt.
    val hostStore by lazy { HostStore(applicationContext) }
    val discovery by lazy { DeviceDiscovery(applicationContext) }
    val stateRepository by lazy { StateRepository(hostStore) }
}
