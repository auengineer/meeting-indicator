# ADR 0002 — REST + short-poll, not WebSocket or SSE

**Status:** Accepted
**Date:** 2026-05-14

## Context

Three clients (Android app, widget, embedded web page) need to know the
device's current mode and reflect it in their UI. They also need to push
changes. Three reasonable transports:

1. **REST + polling** — clients hit `GET /api/state` on a timer.
2. **Server-Sent Events** — clients hold a long-lived `GET /api/events` that
   the server pushes to.
3. **WebSocket** — bidirectional persistent socket.

## Decision

REST endpoints + client-side polling at **1.5 s** (foreground) and **60 s**
(widget).

## Why

- CircuitPython's HTTP server is request-response and shares the main loop
  with the NeoPixel animation tick. A persistent socket per client means the
  server must service that socket continuously — risk of starving the
  animation or vice versa. With short-poll, every connection completes in
  milliseconds and the server is free to render frames between requests.
- The state we care about is a tiny JSON blob that changes maybe a few
  times an hour. The bandwidth advantage of streaming is theoretical;
  the latency advantage is invisible at 1.5 s (humans perceive ≤2 s as
  "live" for a status indicator).
- REST is trivial on every client: `fetch()` in the embedded page,
  Retrofit/OkHttp on Android, no extra libraries.
- Polling fails gracefully. A timeout = "offline." A streaming connection
  that silently goes stale is harder to detect correctly across clients.

## Trade-offs we accept

- **Wasted bytes when idle.** Each poll is ~250 bytes round-trip with no
  state change. At one client polling 1.5 s that's ~10 KB/min. Negligible
  on LAN.
- **Up to 1.5 s of staleness** between clients. When two clients are open
  and one changes the mode, the other sees the change on its next poll —
  not instantaneous, but well within the perceptual threshold for a desk
  indicator.

## Alternatives considered

- **SSE.** Cleaner than polling on paper, but CircuitPython's HTTP server
  doesn't have first-class SSE support — we'd be manually managing the
  socket, which is exactly the cost we're trying to avoid.
- **WebSocket.** Same problem, plus bidirectional framing we don't need.
  The widget doesn't even keep a process alive long enough for a WS to be
  useful.
- **MQTT via a broker.** Adds infrastructure (a broker on the LAN) for
  a single-device, single-user product. Wrong shape.
