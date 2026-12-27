# BT Breaker

Android Bluetooth link-disruption tool. Surveys BR/EDR and BLE in range, classifies what
it finds, and runs an escalating attack ladder against selected targets.

On-device only. No network, no account, no telemetry.

## The honest premise

Bluetooth has no over-the-air kick. A link belongs to the two controllers that made it.
BT Breaker works the three paths that exist:

1. **Link key overwrite** — force a re-pair; the holder's stored key is replaced.
2. **Slot saturation** — occupy every multipoint slot so their reconnect is refused.
3. **Reconnection race** — page inside the few hundred milliseconds after a drop.

Plus a softer fourth: **name lure**, advertising the target's own name so a human
re-pairs to you.

## Tiers

| Target | Vectors | Hit rate |
|---|---|---|
| Bonded to this phone | drop, hold, unbond, churn, saturate, camp, AVRCP | ~95% |
| Stranger, discoverable + pairable | page storm, bond churn, SDP, GATT, RFCOMM | ~30–50% |
| Stranger, locked | page storm, GATT, RFCOMM, dwell | ~5–15% |

## Vectors

`PAGE` page storm · `SDP` discovery flood · `BOND` key overwrite + camp · `SLOT` HFP+A2DP+SCO ·
`HID` host steal · `GATT` LE probe, held · `RFCOMM` channel sweep · `AVRCP` volume 0 + transport spam ·
`SPOOF` name lure

## Build

```bash
gradle wrapper --gradle-version 8.7
./gradlew :app:assembleDebug
