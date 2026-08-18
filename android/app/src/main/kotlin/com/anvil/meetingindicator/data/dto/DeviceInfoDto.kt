package com.anvil.meetingindicator.data.dto

import kotlinx.serialization.Serializable

/** Wire shape of GET /api/info, per docs/protocol.md §3.1. */
@Serializable
data class DeviceInfoDto(
    val deviceName: String = "",
    val mac: String = "",
    val ip: String = "",
    val firmwareVersion: String = "",
    val apiVersion: Int = 0,
    val hardware: String = "",
)
