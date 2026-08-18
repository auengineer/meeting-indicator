# ADR 0004 — mDNS discovery with manual-IP fallback

**Status:** Accepted
**Date:** 2026-05-14

## Context

The app needs to find the device on the local network. Options:

1. **mDNS / DNS-SD** — device advertises a service, app browses for it.
2. **IP scan** — app pings every IP on the local subnet.
3. **Cloud broker / QR pairing** — device phones home, app reads a code.
4. **User types the IP** — works, ugly.

## Decision

Primary: **mDNS** browsing for `_anvil-meeting._tcp`.
Fallback: **manual IP entry** when discovery fails or a user has a weird
network setup.

The device also publishes its mDNS hostname (`<deviceName>.local`) which the
manual flow accepts in lieu of a raw IP.

## Why

- mDNS is the standard for zero-config LAN discovery and is built into
  CircuitPython 8+ (`mdns.Server`) and Android (`NsdManager`). No new
  dependency on either side.
- The user has stated this product lives on a private LAN, so multicast
  generally works. (Where it doesn't — guest VLANs, corporate networks with
  multicast filtering — we have the manual fallback.)
- IP scanning is hostile to phones (battery, requires aggressive permissions
  on newer Android) and brittle on networks that block ICMP.
- Cloud pairing is wildly out of scope for a personal desk indicator.

## Trade-offs we accept

- **mDNS is unreliable on some routers** (especially older consumer gear and
  enterprise VLANs). Hence the fallback. The discovery screen explicitly
  surfaces "Not finding it?" → "Enter IP" without making the user feel like
  the app is broken.
- **Service name collisions.** If two devices are on the same LAN, the user
  picks from a list. mDNS handles name uniqueness by appending suffixes
  (`anvil-meeting (2).local`).

## Alternatives considered

- **SSDP / UPnP.** Standard but heavier and overkill for our service shape.
- **BLE pairing.** Would solve the discovery problem but requires Bluetooth
  on the device — the FeatherS2 Neo has it, but adding a BLE responder to a
  CircuitPython firmware doubles the complexity of the stack for a
  marginally better first-run flow.
