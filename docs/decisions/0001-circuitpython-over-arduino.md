# ADR 0001 — CircuitPython for firmware, not Arduino C++

**Status:** Accepted
**Date:** 2026-05-14

## Context

The FeatherS2 Neo runs an ESP32-S2. We have three viable firmware stacks:

1. **CircuitPython** — what the legacy code uses (CP 7.3, 2022).
2. **Arduino C++** with the ESP32 core — most popular ESP32 path.
3. **ESP-IDF** (native C) or **esp-rs** — most control, biggest cost.

The new firmware needs: WiFi, mDNS responder, HTTP server (REST + static page),
non-blocking animation loop on a 5×5 NeoPixel matrix, persistent settings on
flash.

## Decision

Stay with **CircuitPython**, upgraded to a current stable release.

## Why

- The legacy code is already CircuitPython. The user is fluent in it; the
  matrix helper library (`feathers2neo.py`) is Python.
- Adafruit ships first-party libraries for everything we need:
  `adafruit_httpserver` (non-blocking HTTP), `mdns` (built into the core),
  `neopixel` for the matrix. No protocol code to write from scratch.
- The animation loop and the HTTP server share one cooperative loop, which
  is *simpler* than Arduino's task model for this scale of project.
- Flash-and-iterate is faster: edit `code.py`, save, REPL reboots. No
  compile step.

## Trade-offs we accept

- **No true OTA.** CircuitPython can't reliably self-update over WiFi the
  way Arduino can with `ArduinoOTA`. Re-flashing is USB. Acceptable for a
  hobbyist desk gadget.
- **Throughput.** The CP HTTP server tops out at maybe a few requests/sec.
  Our protocol polls at 1.5 s from one or two clients — well within budget.
- **Filesystem writes.** CIRCUITPY writes require either the USB to be
  disconnected or `storage.remount("/", readonly=False)` from `boot.py`.
  We pick `boot.py` so the device can persist settings, with the documented
  side effect that the drive is read-only when mounted as USB mass storage.
  Developers edit via the REPL or by toggling `boot.py`.

## Alternatives considered

- **Arduino C++**: Better OTA story and slightly faster HTTP, but it's a
  full rewrite in a different language for marginal benefit at our scale.
- **ESP-IDF / esp-rs**: Overkill. Would dominate the project timeline for
  features we don't need.
- **MicroPython**: Very similar to CP, has better asyncio, but loses the
  Adafruit library ecosystem. Not worth the port cost.
