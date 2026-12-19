# Local multiplayer

## Implemented

- TCP host/join for a local Wi-Fi/LAN connection and Bluetooth RFCOMM for direct 1v1.
- Versioned `FL1` messages encoded as length-prefixed data-stream UTF records.
- Network callbacks are marshalled to the UI thread and host transports are closed with the owning screen/activity lifecycle.
- Pure rules for a seeded single-elimination bracket, odd-player byes, active-match/spectator identification, equal virtual-coin stakes, settlement, and refund. Unit tests cover bracket advancement and one-time settlement.

The bracket screen currently runs a local NPC simulation. Its spectators are simulated entrants. The network host does not currently relay authoritative 60 Hz snapshots or support a multi-client lobby, network tournament, team mode, live spectators, signed result, discovery, QR join or client prediction. Bets are exercised by the local bracket simulation, not synced between network peers. Treat network play as friendly 1v1 only.

## Protocol and Android permissions

Each TCP/Bluetooth payload begins with a protocol version marker (`FL1|`). The transport frames messages with `DataOutputStream.writeUTF` / `DataInputStream.readUTF`. Unknown protocol versions decode to a neutral message. This is a lightweight compatibility check, not cryptographic authentication or tamper-proof signing.

Android's normal `INTERNET` permission is required for TCP sockets even when they connect only to a local hotspot. The app does not contact a public server. No account, matchmaking, cloud-save or real-money service exists.

## Full-device QA still required

Test TCP host/join and Bluetooth host/join on physical devices, verify lifecycle cleanup after backgrounding/disconnects, and test failure messages with invalid addresses and interrupted connections. A multi-device tournament/spectating QA pass is blocked until that transport feature exists.
