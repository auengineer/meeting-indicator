"""5x5 NeoPixel matrix rendering for the Anvil meeting indicator.

Owns `board.NEOPIXEL_MATRIX` and `board.NEOPIXEL_MATRIX_POWER` directly,
deliberately bypassing the legacy `feathers2neo.FeatherS2NeoHelper` so pin
ownership stays clean between this module and `power.py`.

The animation is driven from `code.py`'s main loop. `render(state)` is cheap
when nothing visible has changed and pushes to the strip only when needed.
"""

import time
import math

import board
import neopixel
from digitalio import DigitalInOut, Direction


# Pulse trough multiplier for VIDEO mode — matches the design spec
# (design/project/components.jsx: 0.18 dim, 1.0 bright).
_VIDEO_PULSE_MIN = 0.18

# Matrix power rail — keep this on while the indicator is running.
_power = DigitalInOut(board.NEOPIXEL_MATRIX_POWER)
_power.direction = Direction.OUTPUT
_power.value = True

# auto_write=False so we batch writes and call show() once per frame.
# pixel_order=GRB matches the FeatherS2 Neo's matrix chips (SK6812-family,
# wire byte-order is G,R,B). Sending tuples as (R,G,B) like the legacy
# code did with pixel_order=RGB caused R and G to swap on the wire —
# amber rendered as yellow-green and red as sea-foam.
_strip = neopixel.NeoPixel(
    board.NEOPIXEL_MATRIX,
    25,
    brightness=1.0,
    auto_write=False,
    pixel_order=neopixel.GRB,
)

# Last-rendered cache so we don't reprogram the bus on no-op frames.
_last_color = None
_last_brightness = None


def _hex_to_rgb(hex_str):
    """`#RRGGBB` -> `(r, g, b)`. The state validator already ensures format."""
    return (
        int(hex_str[1:3], 16),
        int(hex_str[3:5], 16),
        int(hex_str[5:7], 16),
    )


def _pulse_factor(t, period):
    """Cosine pulse: 1.0 at t=0, 0.0 at t=period/2, 1.0 at t=period.
    Bright-dim-bright per cycle, matching the design's keyframes."""
    if period <= 0:
        return 1.0
    return (1 + math.cos((t % period) * 2 * math.pi / period)) / 2


def render(state):
    """Render one frame from `state` (a State instance).

    Reads individual fields rather than calling `snapshot()` so we don't
    allocate a dict per frame.
    """
    global _last_color, _last_brightness

    mode = state.get("mode")
    base_brightness = state.get("brightness")

    if mode == "off":
        color = (0, 0, 0)
        brightness = 0.0
    elif mode == "voice":
        color = _hex_to_rgb(state.get("voiceColor"))
        brightness = base_brightness
    elif mode == "video":
        color = _hex_to_rgb(state.get("videoColor"))
        factor = _pulse_factor(time.monotonic(), state.get("blinkRate"))
        brightness = base_brightness * (_VIDEO_PULSE_MIN + (1 - _VIDEO_PULSE_MIN) * factor)
    else:
        return  # unknown mode — leave display untouched

    color_changed = color != _last_color
    brightness_changed = brightness != _last_brightness

    if color_changed:
        print("matrix.render: color {} -> {} (mode={})".format(_last_color, color, mode))
        for i in range(25):
            _strip[i] = color
        _last_color = color

    if color_changed or brightness_changed:
        _strip.brightness = brightness
        _strip.show()
        _last_brightness = brightness


def shutdown():
    """Dim the matrix and cut its power rail. Call at clean teardown."""
    _strip.fill((0, 0, 0))
    _strip.brightness = 0.0
    _strip.show()
    _power.value = False
