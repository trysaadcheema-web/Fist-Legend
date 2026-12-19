# Fist Legend (Android)

2D side-view fighting game (Shadow Fight style feel) built with Kotlin + Jetpack Compose Canvas.

## Features
- 4 fighters with different styles: Kung Fu, Boxing, Muay Thai, Karate — each with a distinct look
- Modes: Story, Versus CPU, Multiplayer (offline)
- Multiplayer over Wi-Fi/Hotspot (TCP) or Bluetooth (RFCOMM) — no internet needed
- Hand-to-hand combat only (punch, kick, block, special) — no guns
- Spring-mass procedural skeleton animation (rigid-body feel, no static keyframes)
- HD night-arena backdrop baked once into an offscreen bitmap and re-used every frame
- Pooled particles, hit-stop, screen shake, knockback and launch physics
- 60fps-style Canvas game loop, modern adaptive launcher icon
- Landscape, fullscreen

## Build
This project is built by GitHub Actions (`.github/workflows/android.yml`). Push to GitHub and download the APK artifact.

Or locally with Gradle + Android SDK:
```bash
gradle assembleDebug
```

## Multiplayer notes
- **Wi-Fi/Hotspot (recommended):** Host turns on phone hotspot, friend connects to it. Host starts hosting and shares the IP shown. Friend enters IP and connects.
- **Bluetooth:** Pair both phones in Android Bluetooth settings first. Host starts hosting. Friend enters host Bluetooth MAC address.

## Controls
- Left side: ◀ ▶ move
- Right side: PUNCH, KICK, BLOCK, SPC (special, uses energy bar)
