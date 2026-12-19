# Fist Legend

An offline, landscape 2D martial-arts fighting game built with Kotlin, Jetpack Compose and Canvas. All fighters and content are original; combat is stylized and non-graphic. Coins are virtual and have no real-money purchase or cash-out path.

## Included in this build

- Cinematic 10-second live-combat splash and first-run fighter setup.
- Responsive hub, story chapter map, CPU fights, gym timing drill, move upgrades, virtual-coin shop, locker, profile, settings and local tournament bracket simulator.
- Seven fighting-style paths, 12 data-driven move definitions per style, six arena themes, generated catalog/achievement content, AI difficulty profiles and original roster additions.
- Fixed 60 Hz simulation, procedural character/arena rendering, synthesized audio and haptics.
- Best-of-three rounds with HUD score pips, jump, grab and equip-dependent melee weapon attacks.
- Fighter appearance preview with selectable skin, hair and outfit colors; a generated rarity-priced catalog for eight equipment layers.
- Three saved outfit slots, weapon durability/repair, claimable achievement rewards, daily login coins, daily challenges and a weekly win challenge.
- Six timed gym drill variants, stat rewards, training energy and equipment bonuses; a local best-of-three team relay mode.
- Story dialogue panels, chapter-specific arenas, 10 original opponents and adaptive CPU profiles.
- Left/right-handed fight controls, adjustable button scale/opacity and screen shake, low-effects toggle and haptics/audio settings.
- Offline TCP/Bluetooth 1v1 transport with versioned, length-prefixed messages.
- Player save, Room history/progression mirror, DataStore audio/haptics settings, and pure JVM tests for combat, progression, tournaments and protocol serialization.

## Current scope

Some requested large features use smaller offline versions. Story has one fight per chapter with dialogue between chapters; gym uses short timing/rhythm drills. The team relay and bracket are local CPU simulations. Network play remains 1v1: multi-client rooms, LAN discovery/QR, networked bracket/spectating/team play and signed results are not included. Control placement drag editing, language/colorblind options, unique combat behavior for every catalog move, and full-device performance/QA remain outstanding. The move catalog and item layers are data-driven; each definition does not yet have its own animation or equipment slot behavior.

## Build and tests

With Android SDK 35, build-tools 35, Gradle 8.9 and JDK 17 installed:

```sh
gradle testDebugUnitTest
gradle assembleDebug
```

CI preserves the SDK platform/build-tools installation workflow and runs both the debug build and JVM tests. No APK was generated as part of this source work.

## Local multiplayer

The app's TCP transport is for a shared Wi-Fi/LAN or hotspot; Bluetooth RFCOMM remains available for direct 1v1. No internet service is contacted. Android requires the normal `INTERNET` permission for TCP sockets even when peers are local. Details and limitations are in [docs/NETWORK.md](docs/NETWORK.md).

## Project notes

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/DECISIONS.md](docs/DECISIONS.md), [docs/NETWORK.md](docs/NETWORK.md) and [docs/QA_CHECKLIST.md](docs/QA_CHECKLIST.md). The current checkout is not a Git repository, so phase commits/pushes cannot be made from this workspace.
