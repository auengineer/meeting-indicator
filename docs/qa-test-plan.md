# Cross-surface QA — v1 sign-off

Walk this plan end-to-end before shipping v1. Every test is manual; the
indicator's whole point is hardware-in-the-loop so automation isn't worth
the cost at this scope.

## Preconditions

- Device flashed with firmware ≥ `0.9.0`, on the same LAN as the phone.
- Android app installed (`com.anvil.meetingindicator.debug` is fine).
- An additional browser device (laptop) on the same LAN for the embedded
  web page tests.
- At least one Glance widget added to the home screen — any size.

If any of the above isn't true, fix it before starting. The plan assumes
a paired, online device.

## How to read each row

| Field | Meaning |
|---|---|
| **ID** | Stable identifier so we can reference failures (e.g., "Q4-2 failed"). |
| **Action** | Exactly what to do. |
| **Expected** | What success looks like. Include a timing budget. |
| **Result** | Mark `✅ pass`, `❌ fail`, or `⚠ partial`. Leave a note on failures. |

---

## Q1 — Setup & pairing

| ID | Action | Expected | Result |
|---|---|---|---|
| Q1-1 | Fresh install: clear app data → open app. | Discovery screen opens, "Looking for your feather." with pulsing blue indicator. | |
| Q1-2 | Wait ≤ 6 s. | Device appears as a card with its name + IP. | |
| Q1-3 | Tap `./connect` on the device card. | Navigates to home; header subtitle shows `<name> · <host>`; green `connected` dot within 2 s. | |
| Q1-4 | Force-stop the app, reopen. | Goes straight to home (host persisted); skips discovery entirely. | |
| Q1-5 | From discovery (force quit + clear data), tap `./manual-ip` → enter device IP → connect. | Navigates to home, same as Q1-3. | |
| Q1-6 | From discovery, type an invalid value containing a space → submit. | Inline error "no spaces" appears below the field; no navigation. | |

## Q2 — State sync from the app

App polls every 1.5 s; optimistic writes apply instantly locally and reconcile on the PUT response.

| ID | Action | Expected | Result |
|---|---|---|---|
| Q2-1 | Tap VOICE in the home-screen mode selector. | Phone LED preview snaps amber **instantly**; physical 5×5 matrix lights solid amber within ~50 ms; haptic feedback fires. | |
| Q2-2 | Tap VIDEO. | Preview and matrix both pulse red (bright → dim → bright over ~1.2 s). Pulse rates feel synchronized. | |
| Q2-3 | Tap OFF. | Preview and matrix both go dark. | |
| Q2-4 | Open the color picker (`› colors` row), tap the emerald swatch under VOICE, then tap VOICE. | Voice color swatch shows green border; matrix lights emerald (`#10b981`). | |
| Q2-5 | In settings, drag the brightness slider to ~20%. | Slider thumb tracks the drag; on release, physical matrix dims; setting persists in the app row label. | |
| Q2-6 | In settings, drag the blink-rate slider while in VIDEO mode. | Pulse period on the matrix visibly changes on release (slower at 3.0 s, faster at 0.4 s). | |

## Q3 — State sync from the embedded web page

| ID | Action | Expected | Result |
|---|---|---|---|
| Q3-1 | On the laptop, open `http://<device>.local/` (or by IP). | Page loads in < 1 s, header shows `<deviceName>.local` and a green `online` indicator. | |
| Q3-2 | Tap VOICE on the embedded page. | Page preview lights amber **instantly**; physical matrix lights amber; phone app reflects the change within 1.5 s (one poll). | |
| Q3-3 | Tap VIDEO on the embedded page. | Page preview + matrix + phone app all show pulsing red within 1.5 s of each other. | |
| Q3-4 | From the phone app, change to OFF. | Embedded page (still open) shows OFF within 1.5 s, header chip stays green. | |
| Q3-5 | Cut WiFi to the device (unplug or kill the AP) and wait 6 s. | Embedded page chip turns red `offline` within 5 s of the timeout. | |

## Q4 — State sync from widgets

Widgets sync via two paths: tap (immediate PUT), and the app pushing state to all widget instances while the app is foregrounded.

| ID | Action | Expected | Result |
|---|---|---|---|
| Q4-1 | With at least one widget on the home screen, change the mode from the app. | Widget repaints with the new mode within ~1.5 s (app push). | |
| Q4-2 | With the app force-stopped, tap the widget. | Matrix toggles between OFF and the widget's configured mode; widget repaints to match. | |
| Q4-3 | Add both a 2×2 and a 1×1 widget, both configured for VOICE. Tap one. | Both widgets reflect the new state within ~50 ms of each other. (Both share `WidgetPrefs` per id but `WidgetSync` covers them all.) | |
| Q4-4 | Add a 4×1 widget configured for VIDEO. Tap it. | Matrix pulses red; the 4×1 tile shows pulsing-mode color + "In meeting"; OTHER widgets (configured for voice) also update their `Active`/`Idle` state. | |
| Q4-5 | Disconnect the device. Tap any widget. | Widget flips to `OFFLINE · Reconnect`. Matrix stays in its last state. | |
| Q4-6 | Reconnect the device. Tap the offline widget. | Tap succeeds, widget returns to active/idle. | |

## Q5 — Connection loss & recovery

| ID | Action | Expected | Result |
|---|---|---|---|
| Q5-1 | While app is on home screen, unplug the device. | Red "Lost connection" banner appears at the top of home within 5 s (after `OFFLINE_THRESHOLD_MS`). | |
| Q5-2 | Tap the banner's `↻ reconnect`. | If the device is still off, banner stays red and a single retry fires (visible in logcat `AnvilHTTP --> GET`). | |
| Q5-3 | Re-power the device. Wait for it to rejoin WiFi (~5 s). | Banner disappears on the next successful poll; subtitle returns to `<name> · <host>` with green dot. | |
| Q5-4 | Disconnect the device permanently. Open settings. | `device` block continues to show the last-known fw version; `power` row shows `—`. | |
| Q5-5 | Walk away from the LAN (turn off WiFi on the phone). | App shows offline within 5 s. Reconnecting the phone to WiFi → state returns within ~2 s. | |
| Q5-6 | Change the device's IP (e.g., kick DHCP, restart the router so it gets a new lease). | App goes offline; `./re-pair` on home or `./forget-device` in settings → discovery finds the device at its new IP → pair completes. | |

## Q6 — Persistence

| ID | Action | Expected | Result |
|---|---|---|---|
| Q6-1 | Set mode = VIDEO, blink = 0.5 s, brightness = 30%, voice color = emerald, device name = `desk-status`. Wait ≥ 3 s. | All values reflected on all three surfaces. | |
| Q6-2 | Unplug the device's USB. | Matrix goes dark immediately. | |
| Q6-3 | Plug USB back in. Wait for boot + WiFi. | Matrix resumes the pulsing video state from Q6-1; app reflects all six fields after the first poll. | |
| Q6-4 | From serial REPL, write garbage into `/settings.json`: `with open("/settings.json","w") as f: f.write("x")`. RST. | Boot logs `persist: load skipped (...)`; device falls back to factory defaults; app reflects defaults after re-pair. | |
| Q6-5 | App `./forget-device` → re-pair. | Saved host cleared and re-saved; device state untouched (still on `desk-status` with all settings preserved on the device side). | |

## Q7 — Validation & error handling

| ID | Action | Expected | Result |
|---|---|---|---|
| Q7-1 | In settings, change device name to an empty string and try to save. | Save chip never enables; supporting text shows the validation rule. | |
| Q7-2 | In settings, type a name with a space. | Inline error `1–32 chars, [A-Za-z0-9-]`; save disabled. | |
| Q7-3 | `curl -X PUT -d '{"blinkRate":99}' http://<device>/api/state`. | Returns 400 with `{"error": "blinkRate must be a number in [0.4, 3.0]"}`; no state change. | |
| Q7-4 | `curl -X PUT -d 'not json' http://<device>/api/state`. | Returns 400 with `{"error": "invalid JSON body"}`. | |
| Q7-5 | `curl -X PUT -d '{"mode":"video","blinkRate":99}' …`. | Validation is transactional — neither field applies; returns 400 referencing blinkRate. | |

## Q8 — Multi-surface concurrent control

These verify the protocol's last-write-wins reality with multiple clients open.

| ID | Action | Expected | Result |
|---|---|---|---|
| Q8-1 | App, embedded page, and a widget all visible (or polling). From the app, tap VOICE. | All three reflect VOICE within their respective poll intervals (app: instant; embedded: ≤ 1.5 s; widget: ≤ 1.5 s while app is foregrounded). | |
| Q8-2 | While in VOICE, change voice color from the embedded page. | App and widget reflect the new color within 1.5 s. | |
| Q8-3 | Rapidly tap app's VOICE → embedded's OFF within 100 ms. | Last write wins (`updatedAt` increments). Final state is whatever landed at the server last. No corruption. | |

---

## Sign-off

A row marked `❌` in any of Q1–Q8 blocks v1 sign-off; track it as an issue
before marking task #19 done. `⚠ partial` is acceptable if documented with
a clear scope (e.g., "Q5-5 works on home WiFi but my office VLAN strips
multicast — same root cause as ADR 0004 noted").

After all rows pass, this doc serves as the regression checklist before
any non-trivial firmware or Android release.
