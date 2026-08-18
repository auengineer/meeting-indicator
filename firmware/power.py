"""Battery + USB power sensing for the FeatherS2 Neo.

Owns `board.BATTERY` (ADC) and `board.VBUS_SENSE` (digital input). Kept
separate from the matrix module so pin ownership doesn't clash.
"""

import board
from analogio import AnalogIn
from digitalio import DigitalInOut, Direction

# 1S LiPo nominal voltage range.
_LIPO_FULL = 4.20
_LIPO_EMPTY = 3.30

# Below this we assume no battery is installed — the ADC reads near 0V or a
# floating value. Anything plausibly a discharged LiPo is still above 2 V.
_NO_BATTERY_THRESHOLD = 2.0

# Empirical calibration from the legacy feathers2neo.py helper. ADC raw value
# divided by this gives volts at the battery. The board's voltage divider plus
# CP's ADC scaling are baked in here — trust the prior-known-good calibration
# rather than re-deriving.
_VBAT_DIVISOR = 5370.0

_vbat = AnalogIn(board.BATTERY)
_vbus = DigitalInOut(board.VBUS_SENSE)
_vbus.direction = Direction.INPUT


def _voltage() -> float:
    return round(_vbat.value / _VBAT_DIVISOR, 2)


def read() -> dict:
    """Read current power state. Returned dict is the `power` sub-object in
    GET/PUT /api/state responses.

    `batteryVoltage` and `batteryPercent` are `None` when no battery is
    detected (e.g. USB-only operation with no LiPo plugged in).
    """
    on_usb = bool(_vbus.value)
    v = _voltage()
    if v < _NO_BATTERY_THRESHOLD:
        return {
            "onUsb": on_usb,
            "batteryVoltage": None,
            "batteryPercent": None,
        }
    percent = (v - _LIPO_EMPTY) / (_LIPO_FULL - _LIPO_EMPTY)
    percent = max(0.0, min(1.0, percent))
    return {
        "onUsb": on_usb,
        "batteryVoltage": v,
        "batteryPercent": round(percent, 2),
    }
