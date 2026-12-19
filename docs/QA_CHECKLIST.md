# QA checklist

## Current phase

- [ ] `gradle assembleDebug`
- [ ] `gradle testDebugUnitTest`
- [ ] `gradle connectedDebugAndroidTest` on an emulator/device (compact 800×360 at 1.3× font and 1280×800 tablet hub coverage)
- [ ] Existing story, versus, Wi-Fi host/join, Bluetooth host/join, fight, and result flows remain usable.
- [ ] Confirm fixed-step combat remains stable at 30, 60, and high-refresh render rates.
- [ ] Verify 2-of-3 round transitions, jumping, throw/grab, weapon attacks, weapon wear/repair, daily/weekly reward claims, achievement claims, and three loadout switching.
- [ ] Verify both LAN peers select their own fighter, map remote/local controls correctly, honor pause synchronization, receive host-authoritative results, and forfeit cleanly after a disconnect.

## Full release

- [ ] Small 16:9 phone, tall 20:9 phone, foldable, and 8–11 inch tablet layouts.
- [ ] System font scale 0.85×, 1.0×, and 1.3× without clipped text or overlapping controls.
- [ ] Host/join over hotspot with four or more devices; tournament bracket, eliminated-player spectating, team match, and virtual-coin stake settlement.
- [ ] Save/restore after fights, purchases, training, process death, and app background/foreground.
- [ ] Extended session performance, audio/socket cleanup, and offline operation with no public network available.
