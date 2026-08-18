"""WiFi + mDNS for the Anvil meeting indicator.

Owns the radio's connection state and the mDNS advertisement. The main loop
in `code.py` calls `ensure_connected()` each tick — cheap when already up,
attempts a single reconnect when not.
"""

import time
import wifi
import mdns

# Matches docs/protocol.md `apiVersion`. Bumped only for breaking protocol changes.
PROTO_VERSION = "1"


def format_mac() -> str:
    """MAC as lowercase, colon-separated, e.g. '7c:df:a1:00:11:22'."""
    return ":".join("{:02x}".format(b) for b in wifi.radio.mac_address)


def device_info(device_name: str, fw_version: str) -> dict:
    """The payload returned by GET /api/info."""
    return {
        "deviceName": device_name,
        "mac": format_mac(),
        "ip": str(wifi.radio.ipv4_address) if wifi.radio.ipv4_address else None,
        "firmwareVersion": fw_version,
        "apiVersion": int(PROTO_VERSION),
        "hardware": "feathers2neo",
    }


def connect_wifi(ssid: str, password: str, max_attempts: int = 5) -> str:
    """Connect with exponential backoff. Returns IP. Raises after max_attempts."""
    backoff = 1.0
    for attempt in range(1, max_attempts + 1):
        try:
            print(f"wifi: connecting to {ssid!r} (attempt {attempt}/{max_attempts})")
            wifi.radio.connect(ssid, password)
            ip = str(wifi.radio.ipv4_address)
            print(f"wifi: ok, ip={ip}")
            return ip
        except (ConnectionError, OSError) as e:
            print(f"wifi: attempt {attempt} failed: {e}")
            if attempt == max_attempts:
                raise
            time.sleep(backoff)
            backoff = min(backoff * 2, 30.0)


def is_connected() -> bool:
    return wifi.radio.connected and wifi.radio.ipv4_address is not None


def ensure_connected(ssid: str, password: str) -> bool:
    """Cheap check + single reconnect attempt. Returns False on failure so the
    caller can throttle and try again next tick."""
    if is_connected():
        return True
    print("wifi: link dropped, attempting reconnect")
    try:
        connect_wifi(ssid, password, max_attempts=1)
        return True
    except Exception as e:
        print(f"wifi: reconnect failed: {e}")
        return False


def start_mdns(device_name: str, fw_version: str) -> mdns.Server:
    """Advertise on mDNS / DNS-SD. The returned Server must stay referenced —
    its lifetime owns the advertisement."""
    server = mdns.Server(wifi.radio)
    server.hostname = device_name
    mac = format_mac()
    server.advertise_service(
        service_type="_anvil-meeting",
        protocol="_tcp",
        port=80,
        txt_records=[
            "fw={}".format(fw_version),
            "mac={}".format(mac),
            "proto={}".format(PROTO_VERSION),
        ],
    )
    print(
        "mdns: {}.local -> _anvil-meeting._tcp:80 (mac={}, fw={})".format(
            device_name, mac, fw_version
        )
    )
    return server
