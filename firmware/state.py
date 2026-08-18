"""In-memory device state for the Anvil meeting indicator.

Schema and validation match docs/protocol.md §3.2. State is in-memory only here —
persistence to settings.json lands in task #8.
"""

import time

# Defaults from protocol.md §5
DEFAULTS = {
    "mode": "off",
    "voiceColor": "#f5b338",
    "videoColor": "#ef4444",
    "blinkRate": 1.2,
    "brightness": 0.6,
    "deviceName": "anvil-meeting",
}

VALID_MODES = ("off", "voice", "video")
_HEX_DIGITS = "0123456789abcdef"
_NAME_CHARS = set(
    "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-"
)


def _valid_hex_color(s):
    if not isinstance(s, str) or len(s) != 7 or s[0] != "#":
        return False
    return all(c in _HEX_DIGITS for c in s[1:].lower())


def _valid_device_name(s):
    if not isinstance(s, str) or not (1 <= len(s) <= 32):
        return False
    return all(c in _NAME_CHARS for c in s)


def _validate_field(key, value):
    """Returns None if valid, else a human-readable error string."""
    if key == "mode":
        if value not in VALID_MODES:
            return "mode must be one of {}".format(", ".join(VALID_MODES))
    elif key in ("voiceColor", "videoColor"):
        if not _valid_hex_color(value):
            return "{} must be a #RRGGBB hex string".format(key)
    elif key == "blinkRate":
        if not isinstance(value, (int, float)) or isinstance(value, bool):
            return "blinkRate must be a number in [0.4, 3.0]"
        if not (0.4 <= value <= 3.0):
            return "blinkRate must be a number in [0.4, 3.0]"
    elif key == "brightness":
        if not isinstance(value, (int, float)) or isinstance(value, bool):
            return "brightness must be a number in [0.0, 1.0]"
        if not (0.0 <= value <= 1.0):
            return "brightness must be a number in [0.0, 1.0]"
    elif key == "deviceName":
        if not _valid_device_name(value):
            return "deviceName must be 1-32 chars of [A-Za-z0-9-]"
    # Unknown keys are silently ignored (protocol.md §3.3 — forward compat)
    return None


class State:
    """Device state with atomic, validated updates."""

    def __init__(self):
        self._data = dict(DEFAULTS)
        self._updated_at = int(time.time())

    def set_initial(self, overrides):
        """Apply boot-time overrides (e.g. from secrets.py or settings.json).
        Validates; silently skips bad values rather than raising — boot must
        proceed even with a corrupt settings file. Does not bump updatedAt.
        """
        for key, value in (overrides or {}).items():
            if key in DEFAULTS and _validate_field(key, value) is None:
                if key in ("voiceColor", "videoColor") and isinstance(value, str):
                    value = value.lower()
                self._data[key] = value

    def snapshot(self):
        """Returns a dict matching GET /api/state."""
        d = dict(self._data)
        d["updatedAt"] = self._updated_at
        return d

    def get(self, key):
        return self._data.get(key)

    def updated_at(self):
        """Cheap monotonic counter, useful for change detection without
        allocating a snapshot dict."""
        return self._updated_at

    def update(self, patch):
        """Apply a partial update. All-or-nothing.

        Returns (ok, error_message, changed_fields).
        On failure no fields are changed and error_message describes why.
        changed_fields is a set of keys whose values actually changed.
        """
        if not isinstance(patch, dict):
            return False, "body must be a JSON object", set()

        # Validate every known field first — transactional.
        for key, value in patch.items():
            err = _validate_field(key, value)
            if err is not None:
                return False, err, set()

        # Normalize hex colors to lowercase (protocol.md §3.2).
        normalized = {}
        for key, value in patch.items():
            if key in ("voiceColor", "videoColor") and isinstance(value, str):
                normalized[key] = value.lower()
            else:
                normalized[key] = value

        # Compute actual diff against current state.
        changed = set()
        for key, value in normalized.items():
            if key in DEFAULTS and self._data.get(key) != value:
                changed.add(key)

        # Apply.
        for key, value in normalized.items():
            if key in DEFAULTS:
                self._data[key] = value

        # Bump updatedAt only when something actually moved; guarantee
        # strict monotonicity even when multiple updates land in the same
        # second.
        if changed:
            print("state.update: {}".format({k: self._data[k] for k in changed}))
            new_t = int(time.time())
            if new_t <= self._updated_at:
                new_t = self._updated_at + 1
            self._updated_at = new_t

        return True, None, changed
