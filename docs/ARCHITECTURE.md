# Architecture

Fist Legend is a single-module Android application. The prototype has been split into focused packages while the Compose navigation and fight renderer remain in the existing activity/renderer files.

## Packages

- `game/engine`: fighter models, skeleton and fixed-step combat simulation.
- `game/ai`: difficulty profiles used by story opponents.
- `data/content`: definitions for moves, chapters, arenas, shop catalog entries and achievements.
- `data/database`: Room entities, DAO, schema version 3 and migrations.
- `data/save`: player save model/repository and DataStore settings.
- `domain`: platform-independent combat, progression and tournament/virtual-coin rules.
- `ui/screens`: hub, onboarding, story, gym, skills, store, locker, profile, settings and tournament simulator.
- root package: Compose activity/navigation, shared visual components, Canvas renderer, audio and local networking.

## Simulation

Render frames feed elapsed time to `GameEngine.update`. The engine accumulates time and advances at 60 Hz with a bounded catch-up count. Large pauses are capped to avoid lifecycle-resume stalls. AI difficulty is selected from a profile, while combat damage, progression and tournament escrow have pure domain rules with JVM tests.

## State and persistence

`PlayerProfileViewModel` exposes profile state through `StateFlow`. The save repository persists player progression in app-private preferences and mirrors profile, training progress, skills, inventory, stats and match history to Room. Room is schema version 3 with explicit migrations. DataStore stores music/SFX volume and haptics. Save writes are serialized; fights and purchases trigger saves. The preferences record remains the startup source for the complete player save, while the Room mirror supports structured history and future migrations.

## Offline networking

The existing TCP and Bluetooth transports support local 1v1 play. Protocol messages carry a version and are length-prefixed through data streams; the host sends the final winner and a disconnected peer forfeits. A tested tournament rules engine supports seeded brackets, byes, spectator identification and virtual-coin escrow for the local NPC cup simulator. Team relay rules back a separate local best-of-three CPU mode. Multi-client tournament hosting, LAN discovery/QR joining, live network spectators, network team matches, cryptographically signed results and client prediction are not implemented.

Android's `INTERNET` manifest permission is needed to open TCP sockets, including sockets used only on a local hotspot. The app does not call an internet service. `ACCESS_NETWORK_STATE` and Wi-Fi/Bluetooth permissions support the local transport features.

## Build and verification

CI uses the existing Android SDK platform/build-tools installation approach, builds the debug APK and runs `testDebugUnitTest`. The local checkout has no Gradle wrapper and is mounted outside a Git repository, so commits and pushes are unavailable here. See `QA_CHECKLIST.md` for the device-level checks that still require Android devices.
