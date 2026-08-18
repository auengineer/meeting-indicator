# Anvil Meeting Indicator — Architecture

A desk indicator that signals to nearby humans whether the user is in a
meeting, and what kind. One device, three control surfaces, one shared
protocol.

## System overview

```
┌────────────────────┐      ┌────────────────────┐      ┌────────────────────┐
│   Android app      │      │ Android widget(s)  │      │  Browser (any)     │
│   (Compose)        │      │ (Glance 2×2, 4×1)  │      │                    │
└─────────┬──────────┘      └─────────┬──────────┘      └─────────┬──────────┘
          │                           │                           │
          │  GET/PUT /api/state       │  GET/PUT /api/state       │  GET /
          │  (poll @ 1.5 s)           │  (poll @ 60 s + on tap)   │  GET/PUT /api/state
          │                           │                           │  (poll @ 1.5 s)
          └───────────────┬───────────┴───────────────────────────┘
                          │
                  LAN (mDNS: _anvil-meeting._tcp)
                          │
                  ┌───────▼────────┐
                  │ FeatherS2 Neo  │
                  │ (ESP32-S2,     │
                  │  CircuitPython)│
                  │                │
                  │ • HTTP server  │
                  │ • mDNS server  │
                  │ • 5×5 NeoPixel │
                  │ • settings.json│
                  └────────────────┘
```

## Surface responsibilities

### Firmware (`/firmware`)
- Owns device state. Persists to `settings.json` on the CIRCUITPY filesystem.
- Serves the REST API and the embedded web page from a single HTTP server.
- Advertises itself via mDNS.
- Drives the 5×5 NeoPixel matrix at ~30 Hz: solid color (VOICE) or sinusoidal
  pulse (VIDEO). All animation runs in the main loop alongside HTTP polling
  with no blocking sleeps.

### Embedded web page (`/web`)
- One static `index.html` baked into the firmware bundle, served at `GET /`.
- Vanilla JS, no framework. Inline CSS using a compact subset of the Anvil
  design tokens (system-ui fallback for fonts; the device must not depend on
  the internet for fonts).
- Same protocol as the Android app: poll `GET /api/state`, send `PUT /api/state`
  on tap.

### Android app (`/android`)
- Kotlin + Compose, min SDK 26.
- Discovery via NsdManager → manual-IP fallback.
- Home / Settings screens with the LED matrix preview as the hero component.
- DataStore for the resolved host and user preferences.
- Foreground polling at 1.5 s, paused when the app is backgrounded.

### Android widgets (`/android` — same module, separate manifest entries)
- Glance widgets in two sizes (2×2 and 4×1).
- Each widget has its own configuration activity to pick which meeting mode
  (VOICE or VIDEO) the tap-target represents.
- Background refresh on a 60 s cadence via WorkManager; immediate refresh on
  tap.

## Shared contract

[docs/protocol.md](./protocol.md) defines the wire format. Every surface
implements against that doc. Changes to the protocol require coordinated PRs
across firmware, Android, and the embedded page — bump `apiVersion` if the
change is breaking.

## What lives where

```
meeting-indicator/
├── android/                 Kotlin + Compose app + widgets
├── firmware/                CircuitPython code that runs on the FeatherS2 Neo
│   └── legacy/              The old Patlite-style firmware (kept until new fw is verified)
├── web/                     The embedded HTML page (copied into firmware/ at build/flash time)
├── design/                  Handoff bundle from claude.ai/design — design tokens + screen mocks
├── anvil_design/            Anvil brand redesign source — typography, colors, logo assets
└── docs/
    ├── protocol.md          Wire contract (source of truth)
    ├── architecture.md      This file
    ├── led-matrix-spec.md   LED matrix component spec across all three surfaces
    └── decisions/           Architecture Decision Records
```

## Non-goals

These are deliberately out of scope:

- **Multi-device.** One user, one device. If multiple devices appear on mDNS,
  the app shows a picker but each phone pairs with one at a time.
- **Cloud / remote control.** LAN only. No account, no NAT traversal, no
  push notifications from the device.
- **Auth.** Trusted-LAN model. Anyone on the network can change the mode.
  This is the same trust assumption as a smart bulb.
- **OTA firmware updates.** Re-flashing is a manual operation over USB.
- **Auto-detection of actual meetings.** The device is *manually controlled*.
  Calendar / Zoom / Teams integration is a future project, not v1.

## Threading / concurrency

Firmware: single-threaded main loop. Each tick: poll HTTP server (non-blocking),
advance animation phase, write NeoPixel buffer if dirty. No `asyncio`, no
threads — the CircuitPython HTTP server is built around `socket.setblocking(False)`
and that's what we use.

Android: standard Compose + coroutines. The polling loop runs in a
`viewModelScope` and is gated by `Lifecycle.State.STARTED`.

Widgets: WorkManager periodic work + `ActionRunCallback` on tap. No
long-running background state held in the widget process; each refresh is
stateless.
