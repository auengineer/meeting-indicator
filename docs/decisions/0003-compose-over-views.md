# ADR 0003 — Kotlin + Jetpack Compose for Android, with Glance for widgets

**Status:** Accepted
**Date:** 2026-05-14

## Context

Android has two viable UI stacks: the legacy `View` system (XML layouts +
Java/Kotlin) and Jetpack Compose (declarative Kotlin). For widgets there's a
parallel split: classic `RemoteViews` vs Glance (Compose-based widget API).

The app needs a custom LED matrix preview that animates and reacts to state,
custom mode buttons matching the Anvil design tokens, and broadly modern UX.

## Decision

- App: **Kotlin + Compose**, Material 3, min SDK 26 (Android 8.0).
- Widgets: **Glance**.

## Why

- The LED matrix component is the hero element across all surfaces. It's a
  custom drawing problem with state-driven animation — exactly Compose's
  sweet spot. Doing it in `Canvas` from a `View` is a regression to imperative
  invalidation patterns.
- The design tokens map cleanly to a Compose `Theme` with custom colors and
  type families, including downloadable fonts for Space Grotesk + JetBrains
  Mono.
- Glance lets the widget share design primitives (colors, the mini LED
  preview) with the app rather than maintaining two parallel implementations
  in different paradigms.
- Min SDK 26 covers >95% of active Android devices and unlocks adaptive
  icons, notification channels, and a generally less compatibility-shimmed
  Compose surface.

## Trade-offs we accept

- **Glance widget feature gaps.** Glance still has limitations vs. `RemoteViews`
  (e.g. limited custom drawing in the widget itself). The widget's "mini LED
  preview" will be a static colored square, not the animated grid. Acceptable
  — the full grid lives in the app.
- **Some readers may not know Compose.** Acceptable: it's the documented
  Android default in 2026.

## Alternatives considered

- **XML Views + RemoteViews widgets.** Mature but more code, parallel UI
  stacks for app and widget, and harder custom drawing for the LED grid.
- **Flutter / React Native.** Buys nothing — there's no iOS target, no web
  target, no shared business logic worth the cross-platform overhead. The
  embedded web page is its own thing and shares the protocol contract, not
  UI code.
