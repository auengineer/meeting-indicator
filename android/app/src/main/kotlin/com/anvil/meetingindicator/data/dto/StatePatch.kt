package com.anvil.meetingindicator.data.dto

import kotlinx.serialization.Serializable

/**
 * Partial-update body for PUT /api/state. Every field is optional; the JSON
 * encoder is configured with `encodeDefaults = false`, so unspecified keys
 * are omitted on the wire — matching docs/protocol.md §3.3.
 */
@Serializable
data class StatePatch(
    val mode: String? = null,
    val voiceColor: String? = null,
    val videoColor: String? = null,
    val blinkRate: Float? = null,
    val brightness: Float? = null,
    val deviceName: String? = null,
)
