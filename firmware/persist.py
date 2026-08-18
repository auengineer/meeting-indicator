"""Persist user-settable state to `/settings.json` on the CIRCUITPY filesystem.

Writes require `boot.py`'s `storage.remount("/", readonly=False)` to have run
(see firmware/README.md for the trade-off). When the filesystem is read-only
— typically because someone connected USB without the remount — saves fail
softly and the device keeps running in-memory.
"""

import json

SETTINGS_PATH = "/settings.json"

# Subset of state.DEFAULTS we actually want to round-trip across reboots.
# Computed fields (updatedAt, power) are intentionally not persisted.
PERSISTED_KEYS = (
    "mode",
    "voiceColor",
    "videoColor",
    "blinkRate",
    "brightness",
    "deviceName",
)


def load() -> dict:
    """Read the settings file. Returns an empty dict on any error so boot
    proceeds with built-in defaults rather than crashing on bad input."""
    try:
        with open(SETTINGS_PATH, "r") as f:
            data = json.loads(f.read())
    except (OSError, ValueError) as e:
        print("persist: load skipped ({})".format(e))
        return {}
    if not isinstance(data, dict):
        print("persist: settings.json is not an object, ignoring")
        return {}
    return data


def save(state) -> bool:
    """Write the persisted subset of `state` (a State instance) to flash.
    Returns True on success, False if the filesystem is RO or another write
    error occurs. Callers are expected to throttle this."""
    data = {key: state.get(key) for key in PERSISTED_KEYS}
    try:
        with open(SETTINGS_PATH, "w") as f:
            f.write(json.dumps(data))
        return True
    except OSError as e:
        print("persist: save failed ({})".format(e))
        return False
