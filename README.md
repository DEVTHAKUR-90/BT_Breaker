<div align="center">
<pre>
        ▄▄
       ██
      ██
   ▄▄▄████▄▄▄
      ██
   ▀▀▀████▀▀▀
      ██
       ██
        ▀▀

██████╗ ████████╗  ██████╗ ██████╗ ███████╗ █████╗ ██╗  ██╗███████╗██████╗
██╔══██╗╚══██╔══╝  ██╔══██╗██╔══██╗██╔════╝██╔══██╗██║ ██╔╝██╔════╝██╔══██╗
██████╔╝   ██║     ██████╔╝██████╔╝█████╗  ███████║█████╔╝ █████╗  ██████╔╝
██╔══██╗   ██║     ██╔══██╗██╔══██╗██╔══╝  ██╔══██║██╔═██╗ ██╔══╝  ██╔══██╗
██████╔╝   ██║     ██████╔╝██║  ██║███████╗██║  ██║██║  ██╗███████╗██║  ██║
╚═════╝    ╚═╝     ╚═════╝ ╚═╝  ╚═╝╚══════╝╚═╝  ╚═╝╚═╝  ╚═╝╚══════╝╚═╝  ╚═╝
</pre>

**Bluetooth link-disruption lab for Android.**

Finds devices in range, works out what they are, and fights for the link.

![platform](https://img.shields.io/badge/platform-Android%208.0%2B-7FD4FF?style=flat-square)
![language](https://img.shields.io/badge/language-Kotlin%202.0-7F52FF?style=flat-square)
![ui](https://img.shields.io/badge/ui-Jetpack%20Compose-4285F4?style=flat-square)
![network](https://img.shields.io/badge/network-none-4BE3A2?style=flat-square)
![license](https://img.shields.io/badge/license-private-FFC24B?style=flat-square)

</div>

```
─────────────────────────────────────────────────────────────────────────────
```

## Contents

- [The premise](#the-premise)
- [Capability tiers](#capability-tiers)
- [Vectors](#vectors)
- [Dwell](#dwell)
- [Learning](#learning)
- [Classification](#classification)
- [Screens](#screens)
- [Architecture](#architecture)
- [Requirements](#requirements)
- [Build](#build)
- [Permissions](#permissions)
- [Data](#data)
- [Limits](#limits-stated-plainly)
- [Roadmap](#roadmap)
- [Disclaimer](#disclaimer)

---

## The premise

Bluetooth has no over-the-air kick. A link belongs to the two controllers that made it,
and a third party cannot terminate it. Anything claiming otherwise is describing one of
three workarounds.

BT Breaker implements all three, plus a fourth that is not an eviction at all:

| # | Path | Mechanism |
|---|---|---|
| 1 | **Link key overwrite** | Force a re-pair. The holder's stored key is replaced and the device drops them. Requires the target to be discoverable *and* pairable. |
| 2 | **Slot saturation** | Occupy every multipoint slot with profiles. A device with no free slot refuses the holder's reconnect. |
| 3 | **Reconnection race** | Page inside the few hundred milliseconds after a drop, before the holder's stack finishes its backoff. |
| 4 | **Name lure** | Advertise the target's own name. The human re-pairs to you. |

Everything here is a race, an occupancy, or a social nudge. Nothing is forced.

---

## Capability tiers

Success depends almost entirely on the target's state, not on the software.

| Target state | Vectors available | Realistic hit rate |
|---|---|---|
| Bonded to this phone | drop, hold, unbond, churn, camp, saturate, AVRCP | ~95% |
| Stranger, discoverable + pairable | page storm, bond churn, SDP flood, GATT, RFCOMM | ~30–50% |
| Stranger, locked | page storm, GATT probe, RFCOMM sweep, dwell | ~5–15% |

---

## Vectors

| Vector | What it does | Visible to the victim |
|---|---|---|
| `PAGE` | Three insecure RFCOMM bursts at 0 / 60 / 140 ms, priority-preempted | Reconnect failures |
| `SDP` | Repeated `fetchUuidsWithSdp` flood | Nothing |
| `BOND` | `createBond` → cancel → `removeBond`, alternating transports, then **camp** | Device vanishes, needs re-pairing |
| `SLOT` | HFP + A2DP + SCO held open to exhaust multipoint | Refused connection, jitter |
| `HID` | Register as HID host — outright steal on single-host peripherals | Keyboard or mouse changes owner |
| `GATT` | LE central probe, cache refresh, 2M PHY, notification priming, held open | Nothing |
| `RFCOMM` | Channel sweep 1–12 for non-SPP records | Nothing |
| `AVRCP` | Absolute volume to zero plus transport spam | Volume dies |
| `SPOOF` | Advertiser plus GATT server carrying the target's name | Their device reappears under a familiar name |

**Camp** — after a successful bond overwrite the ladder immediately re-pages three times
so the holder cannot return.

---

## Dwell

For single-slot devices that cannot be evicted, `DWELL` confirms reachability, then sits
and presses lightly every three seconds until the holder's link drops, and strikes inside
that window. Bounded by a configurable timeout.

This is the only vector that beats a locked single-slot device, and it only works if the
device actually drops on its own.

---

## Learning

Every attempt updates a Beta posterior per `(device kind, vector)`. Plans are ordered by
UCB1, so untried vectors get explored and failing ones sink. Posteriors decay 1.5% per
session so the table does not ossify.

The **Matrix** screen renders the table. A red row means the classifier is wrong for that
device class and you can see it immediately instead of guessing.

---

## Classification

- Full 24-bit Class of Device decode, including service bits
- BLE Appearance category decode
- Curated OUI vendor table with risk tiers
- Randomized-MAC detection with a confidence penalty
- Median RSSI filtering and log-distance ranging in metres
- Confidence gate — below 0.45 the target is probed, never attacked

Distance is computed from the advertiser's own TX power where available:

```
d = 10 ^ ((P_tx - RSSI) / (10 * n))     n = 2.5 indoors
```

---

## Screens

| Tab | Purpose |
|---|---|
| **Radar** | Live sweep, blips positioned by measured distance, tier and confidence per device, trace strip underneath |
| **Watch** | Starred targets, per-device win rate, chase-all |
| **Matrix** | Learned kind × vector win-rate grid |
| **Log** | Every attempt, CSV export |
| **Setup** | Auto-attack, dwell, aggression tier, range gate, radio cycle, drop-all |

---

## Architecture

```
                    ┌──────────────┐
                    │   Scanner    │  inquiry, then LE sweep
                    └──────┬───────┘
                           ▼
                    ┌──────────────┐
                    │  Classifier  │  CoD · Appearance · OUI · RSSI
                    └──────┬───────┘
                           ▼
   ┌───────────┐    ┌──────────────┐    ┌──────────┐
   │   Dwell   │◀──▶│    Engine    │◀──▶│  Priors  │
   └───────────┘    └──────┬───────┘    └──────────┘
                           │
                    ┌──────▼───────┐
                    │ RadioWorker  │  single thread, priority queue
                    └──────┬───────┘
                           ▼
                    ┌──────────────┐
                    │   Takeover   │  page · bond · slot · gatt · rfcomm · avrcp
                    └──────┬───────┘
                           ▼
                    ┌──────────────┐
                    │   LinkProbe  │  error taxonomy
                    └──────────────┘
```

Android's Bluetooth stack is not concurrency-safe, so every radio call funnels through one
worker thread. Page bursts enter at `P_PREEMPT` and jump the queue — a reconnection race is
never lost behind a slow bond churn.

`Engine` holds one mutex per MAC and a global semaphore sized by the aggression tier.

---

## Requirements

- Android 8.0 (API 26) or newer
- Bluetooth Classic **and** LE
- Below Android 12, system location services must be switched on
- Battery-optimisation exemption recommended — Samsung and Xiaomi reap the service otherwise

---

## Build

Requires JDK 17. The Gradle wrapper is generated on first use.

```bash
gradle wrapper --gradle-version 8.9
./gradlew :app:assembleDebug
```

Output:

```
app/build/outputs/apk/debug/app-debug.apk
```

### Via GitHub Actions

Push to `main`, then open the **Actions** tab → the `Build Debug APK` run → **Artifacts** →
download `app-debug.zip` → extract. The APK is inside.

Debug-signed, so enable *Install unknown apps* for your file manager or browser first.

---

## Permissions

| Permission | Why |
|---|---|
| `BLUETOOTH_SCAN` (`neverForLocation`) | discovery |
| `BLUETOOTH_CONNECT` | names, bond state, connect, disconnect |
| `BLUETOOTH_ADVERTISE` | lure, bond requests |
| `ACCESS_FINE_LOCATION` (≤ API 30) | scan results |
| `POST_NOTIFICATIONS` | foreground notification |
| `FOREGROUND_SERVICE` + `_CONNECTED_DEVICE` | survive screen-off |
| `WAKE_LOCK` | hold the CPU through a cycle |
| `VIBRATE` | haptic on link and on failure |

No `INTERNET` permission is declared. Nothing leaves the device.

---

## Data

- `state.json` — targets, watchlist and the learned matrix, debounced
- `attempts.jsonl` — one line per attempt
- CSV export via the Log tab, schema-versioned, one row per attempt, shared through the file provider

---

## Limits, stated plainly

- No over-the-air kick.
- Dwell only helps on devices that drop on their own.
- Lure needs the human to re-pair.
- Priors need roughly six samples per class before beating the static order — early runs are worse than a fresh install.
- Indoors, plan on 10–25 m. 100 m is CODED line-of-sight with a clean path.
- Non-discoverable + non-pairable + single-slot devices are effectively immune.
- Android caps concurrent GATT; instability appears well before the 32 hard limit.
- Discovery and attack share one radio — a 30-device watchlist is a queue, not 30 parallel attacks.

---

## Roadmap

- [ ] Bench calibration mode to seed the matrix
- [ ] OUI table generator from the IEEE CSV
- [ ] Dwell pressure tuning for devices that time out their own page scan
- [ ] Multi-target race scheduler
- [ ] Session replay harness

---

## Disclaimer

Not affiliated with the Bluetooth SIG or any hardware vendor. Disturbs other people's
links; expect to re-pair things afterwards. Use it on your own gear first.

---


## License

Proprietary, all rights reserved. Personal and non-commercial use only — no
redistribution, no store publication, no commercial use without written
permission. See [LICENSE](LICENSE) for the full terms.
