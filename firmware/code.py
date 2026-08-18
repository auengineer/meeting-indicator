"""Anvil meeting indicator — main loop.

Stage: task #8 complete. State now persists to /settings.json across reboots,
with throttled writes to spare the flash. v1 firmware is feature-complete.
"""

import time
import socketpool
import wifi

from adafruit_httpserver import Server

import net
import api
import matrix
import persist
from state import State

try:
    from secrets import secrets
except ImportError:
    print("FATAL: secrets.py not found. Copy secrets.example.py to secrets.py.")
    raise

FW_VERSION = "0.9.0"

# ─── Boot: state ──────────────────────────────────────────────────────────
device_state = State()
# Layer in order of precedence: defaults (in State()) ← secrets ← settings.json
device_state.set_initial({"deviceName": secrets.get("device_name", "anvil-meeting")})
device_state.set_initial(persist.load())

# ─── Boot: WiFi + mDNS ────────────────────────────────────────────────────
ip = net.connect_wifi(secrets["ssid"], secrets["password"])
mdns_server = net.start_mdns(device_state.get("deviceName"), FW_VERSION)  # kept referenced

# ─── HTTP ─────────────────────────────────────────────────────────────────
pool = socketpool.SocketPool(wifi.radio)
server = Server(pool, "/web", debug=False)
api.register_routes(server, device_state, FW_VERSION)

print(
    "http: ready at http://{}/  and  http://{}.local/".format(
        ip, device_state.get("deviceName")
    )
)
server.start(ip, 80)

# ─── Persistence cadence ──────────────────────────────────────────────────
# Coalesce rapid back-to-back changes so we don't write to flash on every PUT.
# Lossy by up to PERSIST_DEBOUNCE_S seconds on power loss — acceptable for a
# desk indicator where the user is the only writer.
PERSIST_DEBOUNCE_S = 2.0
_persisted_at = device_state.updated_at()
_last_persist_attempt = 0.0

# ─── Main loop ────────────────────────────────────────────────────────────
while True:
    if not net.ensure_connected(secrets["ssid"], secrets["password"]):
        time.sleep(2)
        continue

    try:
        server.poll()
    except OSError as e:
        print("http: poll error {}".format(e))

    matrix.render(device_state)

    now = time.monotonic()
    if (
        device_state.updated_at() != _persisted_at
        and now - _last_persist_attempt >= PERSIST_DEBOUNCE_S
    ):
        if persist.save(device_state):
            _persisted_at = device_state.updated_at()
        _last_persist_attempt = now

    time.sleep(0.02)
