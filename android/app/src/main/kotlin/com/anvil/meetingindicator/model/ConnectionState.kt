package com.anvil.meetingindicator.model

/**
 * The app's view of how well it can talk to the device. Surfaces compute
 * their offline/connecting indicators from this.
 *
 * - `Connecting`: initial state, or after a host change, before the first
 *   successful poll.
 * - `Connected`: at least one successful response in the last 5 s.
 * - `Offline`: no successful response in the last 5 s.
 */
enum class ConnectionState { Connecting, Connected, Offline }
