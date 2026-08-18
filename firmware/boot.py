# boot.py — runs once at every power-on, before code.py.
#
# 1. Remounts CIRCUITPY read-write so the firmware can persist settings.json.
#    Side effect: while plugged in over USB, the host sees CIRCUITPY as
#    read-only. Comment out the remount line, hard-reset, edit, restore
#    when you need to copy files from the host.
#
# 2. Cuts power to the single onboard status NeoPixel so CircuitPython's
#    framework-level patterns (yellow safe-mode flash, red error pulse)
#    can't light it. The 5×5 matrix is on a separate power rail
#    (NEOPIXEL_MATRIX_POWER) and is unaffected.

import storage
import board
import digitalio

storage.remount("/", readonly=False)

# Status LED off — cut the rail rather than fighting CP for the pin.
_status_power = digitalio.DigitalInOut(board.NEOPIXEL_POWER)
_status_power.direction = digitalio.Direction.OUTPUT
_status_power.value = False
