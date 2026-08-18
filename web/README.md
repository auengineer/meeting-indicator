# web

The single-file HTML page the device serves at `GET /`.

The firmware reads this file once at boot into RAM (~6 KB) and serves it
from memory on every request, so request handling never touches the
filesystem. Copy `index.html` to `CIRCUITPY/web/index.html` whenever it
changes; RST to reload.

## Constraints

- One file, `index.html`. Inline CSS, inline JS. **No build step.**
- No framework. No external font CDN, no external scripts. The device must
  work without internet access.
- Target weight: **≤ 2 KB** after minification. The ESP32-S2 serves it from
  flash on every load.
- Mobile-first; functional on desktop.
- Implements the wire protocol in [`../docs/protocol.md`](../docs/protocol.md).

## Flashing

At firmware-flash time the contents of this folder are copied to
`CIRCUITPY/web/` and served by the HTTP server. There is no live-reload —
edit, copy, reboot.
