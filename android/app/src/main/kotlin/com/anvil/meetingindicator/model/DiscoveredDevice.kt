package com.anvil.meetingindicator.model

/**
 * A device that responded to our mDNS browse for `_anvil-meeting._tcp`.
 * [host] is the resolved IPv4/IPv6 string. Clients should hit
 * `http://<host>:<port>/api/info` to confirm identity.
 */
data class DiscoveredDevice(
    val name: String,
    val host: String,
    val port: Int,
)
