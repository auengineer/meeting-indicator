# LED matrix — cross-surface spec

The LED matrix is the hero element of the product. It appears physically on
the FeatherS2 Neo and virtually on every other surface. This doc is the
**canonical contract** all three implementations bind to. If you change a
value here, update it in every surface that references this row of the
table — and the corresponding code.

| Implementation | File | Notes |
|---|---|---|
| Physical (NeoPixel) | [`firmware/matrix.py`](../firmware/matrix.py) | 5×5 WS2812-family, RGB byte order. |
| Android (Compose) | [`android/app/src/main/kotlin/com/anvil/meetingindicator/ui/components/LedMatrix.kt`](../android/app/src/main/kotlin/com/anvil/meetingindicator/ui/components/LedMatrix.kt) | `Canvas` + `drawCircle`. |
| Embedded web | [`web/index.html`](../web/index.html) | CSS grid + `::before` / `::after` pseudo-elements. |

---

## 1. Geometry

| Property | Value | Notes |
|---|---|---|
| Cell count | 25 (5 rows × 5 columns) | Index 0 is top-left. Row-major. |
| Default rendered size | 180 dp / 180 px | Android hero, embedded page hero on tablet. |
| Mini variant | 36 dp / px | `LedMatrixMini`, widget tiles, spec sheets. |
| Bezel corner radius | 12 dp / px | Both virtual surfaces; physical has no bezel. |
| Bezel padding | 4% of size (~7 px @ 180) | Inset from container edge. |
| Cell gap | 8% of cell size (~2 px @ 180) | CSS `gap`; Compose uses constant 2 px gap. |
| Lit dot diameter | 52% of cell size (radius 0.26 × cell) | The colored LED. |
| Off dot diameter | 35% of cell size | The dim always-on indicator. |

The physical matrix is a fixed 5×5 grid on the FeatherS2 Neo; only the
virtual representations have configurable sizes.

## 2. Off-state (dim) appearance

Even when the matrix is "off" (or any unlit cells in VOICE/VIDEO modes),
every cell shows a faint dot so the grid still reads as a 5×5 structure.

| Surface | Off-dot color | Physical equivalent |
|---|---|---|
| Compose | `Color(0x0AFFFFFF)` (~4% white) | — |
| CSS | `rgba(255,255,255,0.04)` | — |
| NeoPixel | n/a — LED is fully dark | `_strip[i] = (0, 0, 0)` |

The off-dot exists on the virtual surfaces only. The real LEDs go fully
dark in OFF mode (the user sees "available, nothing happening" rather than
a glowing grid).

## 3. Lit cell rendering

Per-cell lit appearance, applied in VOICE (steady) and VIDEO (modulated)
modes.

### Body — radial gradient

| Property | Value |
|---|---|
| Gradient center | offset −25% of dot radius up-left from cell center |
| Gradient stops | white (0%) → mode color (45%) → mode color (100%) |
| Radius | ~1.1 × dot radius |

This gives the "lit LED" look with a hot spot off-center. Both Compose
(`Brush.radialGradient`) and CSS (`radial-gradient`) implement it directly.

### Glow — overlapping circles, no shadow blur

| Layer | Radius | Color | Notes |
|---|---|---|---|
| Outer halo | 1.9 × dot radius | mode color @ 45% alpha × opacity | Drawn first (under body). |
| Inner soft | 1.25 × dot radius | mode color @ 60% alpha × opacity | Stacks under body. |
| Body | 1.0 × dot radius | radial gradient (above) | Drawn last. |

CSS uses `box-shadow` for the halo instead of stacked circles — equivalent
visually. The physical NeoPixel has its own natural glow from the LED
itself; we don't synthesize anything else.

## 4. Mode visuals

| Mode | Lit cells | Lit color source | Pulse |
|---|---|---|---|
| OFF | none | — | n/a |
| VOICE | all 25 | `voiceColor` (default `#f5b338` amber) | none — steady |
| VIDEO | all 25 | `videoColor` (default `#ef4444` red) | cosine pulse, see §5 |
| Offline overlay (virtual only) | none lit; "NO SIGNAL" overlay text | — | n/a |

The offline visual is purely a virtual-surface concept; the physical
matrix keeps rendering whatever mode the firmware was last set to, since
"offline" is the client's view of the network, not a device state.

### Offline overlay text

| Property | Value |
|---|---|
| Text | `NO SIGNAL` |
| Style | mono-small (10sp / 10px, letter-spacing 0.15em) |
| Color | `fg-3` (`#4A5575`) |
| Layout | centered on the bezel, lit cells hidden |

## 5. VIDEO pulse curve

The same curve runs on all three surfaces. Drift between implementations
is visible to the user — sync any change here in lockstep.

### Formula

```
factor(t) = (1 + cos((t mod period) × 2π / period)) / 2
opacity(t) = base_brightness × (PULSE_MIN + (1 − PULSE_MIN) × factor(t))
```

Where:

- `t` is monotonic time in seconds.
- `period` is `blinkRate` in seconds (range `[0.4, 3.0]`, validated by the firmware).
- `PULSE_MIN = 0.18` — the dim trough.
- `base_brightness` is the user-set `brightness` (`[0.0, 1.0]`).

At `t = 0` and `t = period`: factor = 1.0 → full bright.
At `t = period / 2`: factor = 0.0 → trough (18% of base brightness).

**One full bright → dim → bright cycle per `period`.** This is the design
keyframe ramp directly:

```
0%, 100% → opacity 1.0
50%      → opacity 0.18
```

### Per-surface implementations

| Surface | Implementation |
|---|---|
| Compose | `rememberInfiniteTransition` + `tween(period × 500ms, easing = FastOutSlowInEasing)` with `RepeatMode.Reverse`. Reverse halves the cycle, so duration is `period × 500ms` for each half-cycle, totaling `period` seconds end-to-end. |
| CSS | `@keyframes pulse { 0%,100% { opacity: 1; } 50% { opacity: 0.18; } }` with `animation-duration` bound to a CSS custom property `--blink` that JS sets from state. |
| NeoPixel | Computed every main-loop tick (~50 fps) via `_pulse_factor(t, period)`; brightness applied via `_strip.brightness = ...` + `_strip.show()`. |

The Compose `FastOutSlowInEasing` and the CSS default `ease-in-out` produce
the same dim-to-bright shape; the firmware uses a pure cosine which is
slightly different mathematically but indistinguishable to the eye at
≤ 30 fps perception.

## 6. Brightness handling

Brightness is a uniform 0..1 multiplier applied **after** color selection
and **before** any rendering / push to hardware.

| Surface | Where it applies |
|---|---|
| Compose | Combined with pulse opacity into the final `alpha` on each `drawCircle` and the gradient body. Off-dots ignore brightness so the grid stays readable when the matrix is dim. |
| CSS | The virtual matrix preview does **not** apply user `brightness` — it always renders at 100% so the preview is legible. Brightness is a device-only concern. |
| NeoPixel | `_strip.brightness = base_brightness × pulse_factor` then `_strip.show()`. The library applies brightness at push time. |

This asymmetry is deliberate: dimming the *preview* on the phone screen
makes the preview hard to see, defeating its purpose. The user sees full
brightness on phone + actual brightness on the desk indicator and reasons
about them independently.

## 7. Color values

Default mode colors are defined in two places that must stay in sync:

| Surface | File | Token |
|---|---|---|
| Compose | `Color.kt` | `Amber = #F5B338`, `Red = #EF4444` |
| CSS | inline `:root` in `web/index.html` | `--amber: #f5b338`, `--red: #ef4444` |
| Firmware | `state.py DEFAULTS` | `voiceColor: "#f5b338"`, `videoColor: "#ef4444"` |
| Protocol | `docs/protocol.md §5` (defaults) | same |

The picker palettes (in `HomeScreen.kt` and `SettingsScreen.kt`) and the
swatches in the embedded page MUST share their first-position default
color with the value above; otherwise newly-paired devices show one swatch
selected while the device's actual state has the firmware default.

## 8. Cross-surface validation

Spot-check matrix:

| Question | How to confirm |
|---|---|
| Are pulse periods aligned? | Set `blinkRate = 1.0` and watch the matrix + phone preview side by side for 10 s. Peaks should align within ~50 ms. |
| Is the trough deep enough? | At max brightness 1.0, the trough should look ~20% as bright as the peak. Measure with a phone's exposure-locked camera if unsure. |
| Do off-dots disappear under daylight? | They should be visible in dim rooms and effectively invisible in direct sun — that's the point. The 4% white alpha is the right balance. |
| Do colors round-trip? | `curl -X PUT -d '{"voiceColor":"#10b981"}' /api/state` → check that all three surfaces show emerald-green, not a hue-shifted version. |

## 9. When to update this doc

Edit this file (and the implementations together) when:

- The pulse curve formula or `PULSE_MIN` changes.
- Default colors change.
- New dimensions for the matrix render (e.g., adding a 60dp mid-size variant).
- A new surface joins (e.g., a desktop app or hardware variant).

Don't edit it for:

- Cosmetic tweaks within a single surface that don't affect cross-surface
  fidelity. Those live in the per-surface code.
