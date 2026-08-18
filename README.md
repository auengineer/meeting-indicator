# Anvil Meeting Indicator

A desk indicator that signals to nearby humans whether you're in a meeting and
what kind. Powered by a FeatherS2 Neo (ESP32-S2) driving a 5×5 RGB NeoPixel
matrix. Three control surfaces share one device.

```
       ┌───────────────┐
       │  ● ● ● ● ●    │     OFF    — available
       │  ● ● ● ● ●    │     VOICE  — solid amber, audio meeting
       │  ● ● ● ● ●    │     VIDEO  — pulsing red, on camera
       │  ● ● ● ● ●    │
       │  ● ● ● ● ●    │
       └───────────────┘
       FeatherS2 Neo on your desk
```

## Repo layout

| Path | What lives here |
|---|---|
| [`firmware/`](firmware/) | CircuitPython code that runs on the FeatherS2 Neo. |
| [`firmware/legacy/`](firmware/legacy/) | The old Patlite-style TCP firmware — preserved for reference until v1 ships, then deleted. |
| [`web/`](web/) | The single-file embedded web page the device serves at `GET /`. |
| [`android/`](android/) | Kotlin + Compose app and Glance widgets. |
| [`docs/`](docs/) | Protocol contract, architecture, ADRs. **Start here.** |

## Where to start

- **New to the project?** Read [`docs/architecture.md`](docs/architecture.md).
- **Implementing one of the surfaces?** Read [`docs/protocol.md`](docs/protocol.md)
  first — it's the contract every surface implements.
- **Wondering why a choice was made?** Browse [`docs/decisions/`](docs/decisions/).

## Status

Pre-v1.
