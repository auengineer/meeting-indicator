# Anvil Meeting Indicator — Wire Protocol

**Status:** v1 (draft, pre-implementation)
**Audience:** firmware (CircuitPython on FeatherS2 Neo), Android app, on-device web page.

This document is the single source of truth for how the three surfaces talk to
the device. Any change here must be reflected in all three implementations
before it ships.

---

## 1. Transport

- **Protocol:** HTTP/1.1 over TCP, port **80**.
- **Encoding:** JSON request and response bodies, `Content-Type: application/json; charset=utf-8`.
- **Network scope:** local LAN only. No auth. No TLS. The device is a private
  desktop indicator on a trusted network; adding TLS to a CircuitPython
  HTTP server is not worth the cost.
- **CORS:** the device responds with `Access-Control-Allow-Origin: *` so the
  embedded page can be opened from any browser on the LAN by IP. Preflight
  (`OPTIONS`) is answered with `Access-Control-Allow-Methods: GET, PUT` and
  `Access-Control-Allow-Headers: Content-Type`. The device also returns
  `Access-Control-Allow-Private-Network: true` to satisfy Chrome's Private
  Network Access opt-in for public-origin pages reaching LAN devices.

## 2. Discovery (mDNS)

The device advertises itself via mDNS / DNS-SD.

| Field | Value |
|---|---|
| Service type | `_anvil-meeting._tcp` |
| Service name | the user-set `deviceName` (default `anvil-meeting`) |
| Port | `80` |
| Hostname | `<deviceName>.local` |

TXT records:

| Key | Example | Notes |
|---|---|---|
| `fw` | `1.0.0` | firmware version |
| `mac` | `7c:df:a1:00:11:22` | MAC, used by clients as a stable device ID |
| `proto` | `1` | protocol version (matches `apiVersion` below) |

Clients **must** treat `mac` as the stable identifier. `deviceName` and IP can
change; `mac` does not.

## 3. Endpoints

### 3.1 `GET /api/info`

Returns immutable-ish device metadata. Clients call this once after discovery
to confirm they reached the right device.

```json
{
  "deviceName": "anvil-meeting",
  "mac": "7c:df:a1:00:11:22",
  "ip": "192.168.1.42",
  "firmwareVersion": "1.0.0",
  "apiVersion": 1,
  "hardware": "feathers2neo"
}
```

### 3.2 `GET /api/state`

Returns the full current state. This is the endpoint clients poll.

```json
{
  "mode": "voice",
  "voiceColor": "#f5b338",
  "videoColor": "#ef4444",
  "blinkRate": 1.2,
  "brightness": 0.6,
  "deviceName": "anvil-meeting",
  "updatedAt": 1715712345,
  "power": {
    "onUsb": true,
    "batteryVoltage": 4.12,
    "batteryPercent": 0.87
  }
}
```

Field reference:

| Field | Type | Range / format | Notes |
|---|---|---|---|
| `mode` | string enum | `off` \| `voice` \| `video` | Required. |
| `voiceColor` | string | `#RRGGBB` | Lowercase hex with leading `#`. |
| `videoColor` | string | `#RRGGBB` | Lowercase hex with leading `#`. |
| `blinkRate` | number | `0.4`–`3.0` seconds | Period of the VIDEO pulse. |
| `brightness` | number | `0.0`–`1.0` | Linear scale applied uniformly. `0` is fully dark. |
| `deviceName` | string | 1–32 chars, `[A-Za-z0-9-]` | Also used as the mDNS instance name. |
| `updatedAt` | integer | unix seconds | Monotonic-ish; bumps on every state change. Clients use it to dedupe. |
| `power` | object | see below | **Read-only.** Live reading; never present in PUT bodies. |
| `power.onUsb` | boolean | — | `true` when USB power is detected (VBUS sense). |
| `power.batteryVoltage` | number \| null | volts | Raw VBAT reading; `null` when no battery is detected. |
| `power.batteryPercent` | number \| null | `0.0`–`1.0` | Mapped from a 1S LiPo curve (3.30 V = 0%, 4.20 V = 100%); `null` when no battery. |

### 3.3 `PUT /api/state`

Updates one or more fields. **Partial updates are allowed** — send only the
fields you want to change. Unspecified fields are unchanged.

Request body (all keys optional):

```json
{ "mode": "video", "videoColor": "#ff2244" }
```

Response: the full new state (same shape as `GET /api/state`), `200 OK`.

Validation:

- Unknown fields → ignored (forward compatibility).
- Out-of-range numbers, malformed hex, unknown mode → `400 Bad Request` with
  `{ "error": "blinkRate must be in [0.4, 3.0]" }`. No partial application — if
  any field fails validation, the whole request is rejected and no state changes.
- Changing `deviceName` triggers an mDNS re-advertisement on the device.
- The `power` field is read-only. If present in a PUT body it is silently
  ignored (treated as an unknown field).

### 3.4 `GET /`

Returns the on-device web page (`text/html`). Lightweight (~2 KB target),
mobile-first, no JS framework. Implements its own minimal client against
`/api/state`.

### 3.5 Errors

All error responses use:

```json
{ "error": "human-readable message" }
```

with the appropriate HTTP status: `400` (validation), `404` (unknown path),
`500` (firmware bug — clients should retry once and surface the device as
offline if it persists).

## 4. State sync model

Clients **poll** `GET /api/state` every **1.5 s** while foregrounded. The
Android widget polls less aggressively (every ~60 s, plus immediately on tap).

Why polling and not WebSocket / SSE: CircuitPython's HTTP server is
request-response and shares the main loop with the NeoPixel animation. A
long-lived socket per client risks starving the animation tick. Polling at
1.5 s is fast enough to feel live (users perceive ≤2 s as "instant" for an
indicator) and trivial to implement reliably.

### 4.1 Optimistic writes

When a client issues `PUT /api/state`, it should:

1. Update its local UI immediately with the requested change.
2. Send the PUT.
3. On success (`200`), reconcile its local state with the returned state.
4. On failure (4xx, 5xx, timeout), revert the optimistic change and surface
   an error.

### 4.2 Connection state

A client is **Connected** if the last poll succeeded within the last 5 s.
**Connecting** during the first attempt after launch / reconnect. **Offline**
otherwise. Surfaces (app banner, widget dim state, web "NO SIGNAL" overlay)
all derive from this same rule.

### 4.3 `updatedAt` and conflict handling

`updatedAt` increments on every server-side state change. Clients store the
last `updatedAt` they observed; if a poll returns a value they haven't seen
yet, the UI animates the change. If two clients PUT concurrently, last write
wins — there is no transactional locking. This is acceptable because the only
realistic concurrent writers are the user's own phone, widget, and embedded
page, and the user is one person.

## 5. Defaults

These are the factory defaults the firmware boots with if no persisted
state exists:

```json
{
  "mode": "off",
  "voiceColor": "#f5b338",
  "videoColor": "#ef4444",
  "blinkRate": 1.2,
  "brightness": 0.6,
  "deviceName": "anvil-meeting"
}
```

## 6. Versioning

The `apiVersion` integer in `/api/info` and the `proto` mDNS TXT key reflect
breaking changes only. Adding new optional fields to `/api/state` does **not**
bump the version; clients ignore unknown fields. Renaming, removing, or
changing the type of a field bumps `apiVersion` and is paired with a
coordinated update across firmware + Android + web.

Today: `apiVersion = 1`.

## 7. Example exchanges

### Discovering and connecting

```
1. Client browses _anvil-meeting._tcp via mDNS → finds "anvil-meeting" at 192.168.1.42
2. GET http://192.168.1.42/api/info
   → 200 { "mac": "7c:df:a1:00:11:22", "apiVersion": 1, ... }
3. Client stores mac as the device ID, begins polling /api/state.
```

### Toggling to VIDEO from the widget

```
PUT http://192.168.1.42/api/state
Content-Type: application/json

{ "mode": "video" }

→ 200
{
  "mode": "video",
  "voiceColor": "#f5b338",
  "videoColor": "#ef4444",
  "blinkRate": 1.2,
  "brightness": 0.6,
  "deviceName": "anvil-meeting",
  "updatedAt": 1715712401
}
```

### Validation failure

```
PUT http://192.168.1.42/api/state
{ "blinkRate": 10 }

→ 400
{ "error": "blinkRate must be in [0.4, 3.0]" }
```
