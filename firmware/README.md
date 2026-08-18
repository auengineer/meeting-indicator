# firmware

CircuitPython firmware for the FeatherS2 Neo. Implements the wire protocol in
[`../docs/protocol.md`](../docs/protocol.md).

> **Current status:** tasks #4–#9 complete. Device now serves the
> embedded control page at `GET /`. Copy `web/index.html` into
> `CIRCUITPY/web/index.html` and the device serves it from RAM.

## Hardware

- Board: Unexpected Maker FeatherS2 Neo (`unexpectedmaker_feathers2_neo`)
- MCU: ESP32-S2 with 4 MB flash
- LEDs: onboard 5×5 RGB NeoPixel matrix, independently powered via `NEOPIXEL_MATRIX_POWER`

## Stack

- **CircuitPython 10.2.1** (upgrading from 7.3.0-beta — see [`legacy/boot_out.txt`](legacy/boot_out.txt))
  - UF2: <https://downloads.circuitpython.org/bin/unexpectedmaker_feathers2_neo/en_US/adafruit-circuitpython-unexpectedmaker_feathers2_neo-en_US-10.2.1.uf2>
  - Requires **TinyUF2 bootloader ≥ 0.33.0** (CP 10.x firmware won't fit on older bootloaders).
- **Adafruit CircuitPython Bundle 20260508** (or newer 10.x bundle)
  - Releases: <https://github.com/adafruit/Adafruit_CircuitPython_Bundle/releases/latest>
- Libraries used:
  - `adafruit_httpserver` — request-response HTTP, non-blocking (from bundle)
  - `neopixel` — matrix driver (from bundle; wrapped by `feathers2neo.py`)
  - `mdns` — built into CP core, no library install needed

## Files

```
firmware/
├── boot.py             Remounts CIRCUITPY rw so settings.json can be written
├── code.py             Main loop (WiFi → mDNS → HTTP → animation tick)
├── net.py              WiFi connect/reconnect + mDNS advertisement
├── state.py            In-memory state with atomic validated updates
├── api.py              HTTP route handlers implementing docs/protocol.md
├── matrix.py           5×5 NeoPixel matrix rendering (OFF / VOICE / VIDEO)
├── power.py            VBAT + VBUS sensing for the `power` response field
├── persist.py          settings.json load/save (debounced from main loop)
├── secrets.py          WiFi credentials (gitignored — copy from secrets.example.py)
├── secrets.example.py  Template
├── settings.json       Persisted user state (created at runtime by #8)
├── feathers2neo.py     Vendored matrix helper (copied from legacy/)
├── lib/                Adafruit CP Bundle libraries (vendored, not committed)
├── web/                Mirror of /web/index.html, copied at flash time (#9)
└── legacy/             Old Patlite-style firmware — retire after v1 ships (#21)
```

## Task #4 — Upgrade + verify checklist

Run these steps in order. The board has to be in front of you with a USB cable.

### 1. Update the TinyUF2 bootloader (only if it's old)

CP 10.x needs TinyUF2 ≥ 0.33.0. To check:

1. Double-tap the **RST** button on the board → it enters bootloader mode and
   appears as a USB drive named `FTHRS2NEOBOOT`.
2. Open `INFO_UF2.TXT` on that drive — look for the bootloader version line.

If it's older than 0.33.0, grab the latest TinyUF2 release for this board:
<https://github.com/adafruit/tinyuf2/releases> and drag the
`update-tinyuf2-feathers2neo-*.uf2` onto `FTHRS2NEOBOOT`. The board reboots
back into the bootloader with the new version.

### 2. Flash CircuitPython 10.2.1

1. Make sure the board is in bootloader mode (`FTHRS2NEOBOOT` drive visible).
2. Download
   [adafruit-circuitpython-unexpectedmaker_feathers2_neo-en_US-10.2.1.uf2](https://downloads.circuitpython.org/bin/unexpectedmaker_feathers2_neo/en_US/adafruit-circuitpython-unexpectedmaker_feathers2_neo-en_US-10.2.1.uf2).
3. Drag the `.uf2` file onto the `FTHRS2NEOBOOT` drive.
4. The board reboots and reappears as `CIRCUITPY`.

Confirm: open `boot_out.txt` on the `CIRCUITPY` drive — it should say
`Adafruit CircuitPython 10.2.1 … FeatherS2 Neo`.

### 3. Install the libraries

1. Download the matching library bundle from
   <https://github.com/adafruit/Adafruit_CircuitPython_Bundle/releases/latest>
   — pick `adafruit-circuitpython-bundle-10.x-mpy-<date>.zip`.
2. Unzip it. From the bundle's `lib/` folder, copy these into `CIRCUITPY/lib/`:
   - `adafruit_httpserver/` (folder)
3. That's all we need for #4. Mode rendering, persistence, etc. don't add
   new libraries — they use the CP core (`wifi`, `socketpool`, `mdns`,
   `neopixel`, `storage`, `json`).

### 4. Copy the firmware files

From this repo to `CIRCUITPY/`:

```
firmware/boot.py             → CIRCUITPY/boot.py
firmware/code.py             → CIRCUITPY/code.py
firmware/feathers2neo.py     → CIRCUITPY/feathers2neo.py
firmware/secrets.example.py  → copy to CIRCUITPY/secrets.py, then edit with your WiFi creds
```

> **Important:** because `boot.py` remounts the drive read-write, the host
> will see `CIRCUITPY` as read-only after the next reboot. Do all the file
> copies *before* the reboot, then eject — or temporarily comment out the
> `storage.remount` line in `boot.py` when you need to edit files from the
> host.

### 5. Watch the serial console

Connect to the board's USB serial port at **115200 baud** (e.g.
[Tio](https://github.com/tio/tio), PuTTY, or `screen /dev/tty.usbmodem* 115200`).
After eject + reboot you should see:

```
matrix: amber sweep
matrix: red pulse preview
matrix: off
wifi: connecting to 'YOUR_SSID'
wifi: ok, ip=192.168.x.y
mdns: advertised anvil-meeting.local -> _anvil-meeting._tcp:80
http: starting on http://192.168.x.y/  and  http://anvil-meeting.local/
```

…plus a slow green pulse on the matrix's corner pixel (heartbeat).

### 6. Verify from another machine on the same LAN

From your laptop / phone browser:

```
http://192.168.x.y/                  → "ok"
http://anvil-meeting.local/          → "ok"
```

Both must work. If only the IP works, mDNS isn't resolving — check that
your router doesn't filter multicast and that you're on the same VLAN.

When all of the above passes, task #4 is done. Tasks #5–#8 will replace
`code.py` with the real firmware.

## OTA updates — editing .py files without USB

Once the device is in its final location, plugging in a USB cable every
time you want to tweak a file is impractical. **CircuitPython Web Workflow**
(built into CP 8+) gives us a file editor + uploader over HTTP, no extra
libraries needed.

### One-time setup (over USB)

1. Copy `settings.toml.example` to `CIRCUITPY/settings.toml` and fill in:
   - `CIRCUITPY_WIFI_SSID` / `CIRCUITPY_WIFI_PASSWORD` — same WiFi as `secrets.py`.
   - `CIRCUITPY_WEB_API_PASSWORD` — pick something memorable; you'll type
     it every time you open the editor.
   - `CIRCUITPY_WEB_API_PORT = 8080` — keep this. Port 80 is occupied by
     our app server.
   - `CIRCUITPY_WEB_INSTANCE_NAME = "anvil-meeting"` — matches the device
     name so the URL is consistent.
2. Eject. Device reboots, Web Workflow starts on port 8080.

### Day-to-day OTA workflow

Open either of these in any browser on the LAN:

- **Native UI** — `http://anvil-meeting.local:8080/` — basic file tree,
  text editor, upload button, REPL, soft-reboot button.
- **Polished UI** — `https://code.circuitpython.org/` — paste the device's
  address (`anvil-meeting.local:8080`), enter the password, get a nicer
  Mu-style editor. Same Workflow API under the hood.

Edit a file → save → click **soft reboot** → device reloads `code.py` with
the new code, no USB required.

### What OTA can and can't do

| Can | Can't |
|---|---|
| Update `code.py`, `matrix.py`, `state.py`, `api.py`, `net.py`, etc. | Update CircuitPython itself — that's still a UF2 / esptool flash. |
| Upload new files (e.g., `web/index.html`) | Update the TinyUF2 bootloader. |
| Reboot the device. | Recover from a hard crash that prevents WiFi from coming up — physical RST or USB is still your safety net. |
| Read the serial REPL live in the browser. | Wipe / erase flash. |

### Conflicts to remember

- Web Workflow on port 8080, app HTTP server on port 80. **Don't change
  either** without updating `settings.toml` and the Android `RetrofitFactory`
  base URL respectively.
- Web Workflow needs to write to the filesystem at runtime — that requires
  `boot.py`'s `storage.remount("/", readonly=False)`. We already do this.
- The host's CIRCUITPY drive stays read-only as a side effect of the
  remount. Web Workflow is your replacement.

## Read-only filesystem caveat

CircuitPython's CIRCUITPY drive is mounted read-only when the host has it.
For `settings.json` writes to persist, `boot.py` must call
`storage.remount("/", readonly=False)`. The trade-off: while plugged in,
the drive is read-only as far as the host is concerned, and edits happen
via the REPL or by temporarily commenting out the remount.
