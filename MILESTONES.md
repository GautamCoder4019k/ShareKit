# Milestones

## Milestone 1: encrypted transfer on the same Wi‑Fi — done

- Android, iPhone and Mac find each other over mDNS and send files over TCP.
- Ed25519 identities, X25519 key exchange, XChaCha20‑Poly1305 stream encryption, BLAKE2b file hashes.
- A 6‑digit code from the handshake that both people compare.

## Milestone 2: Android ↔ Android with no shared network — done

- Wi‑Fi Direct transport: the receiver hosts a group, the sender finds it through P2P DNS‑SD and joins it.
- `CombinedTransport` merges LAN and Wi‑Fi Direct, lists each device once and falls back between them.
- About 25 MB/s on 5 GHz.

Loose ends:

- [ ] Test Wi‑Fi Direct on an R8 release build.
- [ ] Check LAN still works with the nearby‑devices permission denied.
- [ ] Stop Receive recreating its group on a short pause (for example MIUI's low‑battery popup).
- [ ] Handle senders that can't join a 5 GHz group: a clear message or a 2.4 GHz fallback.

## Milestone 3: trusted devices and saved data

Settings, history and the trust list are saved as small JSON files next to `identity.bin` (written to a temp file, then moved into place). KStore was the first pick, but it only reads asynchronously, and the app needs the saved settings before its first screen.

- [x] Save settings between launches. "Everyone" turns back into "Contacts" after 10 minutes and on every launch.
- [x] Save transfer history between launches (last 200).
- [x] Trust list with each device's identity key, name and date added.
- [x] The engine marks each transfer as trusted, new or key changed, from the identity key proven in the handshake.
- [x] Accepting after comparing the code makes both devices remember each other.
- [x] Trusted devices skip the code but still ask to accept; a changed key shows a warning and the code.
- [x] Enforce the Contacts / Everyone setting: in Contacts mode only trusted devices can send, and the sender is told to ask for Everyone.
- [x] Device list marks remembered devices as Trusted (by device ID; the key is checked in the handshake).
- [x] Settings: a Trusted devices list with remove.
- [x] Engine tests for trusted, new and changed keys and for Contacts mode; file store tests.
- [x] Check on two phones that the second transfer skips the code.

Later in this area:

- [ ] Identity key in Android Keystore / Apple Keychain (KSafe 3.3.2, `eu.anifantakis:ksafe`).

## Milestone 4: iPhone and Mac with no shared network

While receiving, an Android phone shows a standard Wi‑Fi QR code for its Wi‑Fi Direct group (qrose 1.3.1), with the network name and password written underneath. The iPhone Camera app joins the network from the QR code; a Mac joins from its Wi‑Fi menu. ShareKit then finds the Android phone over Bonjour as on any shared network.

- [x] Receive shows the group's Wi‑Fi QR code and password, only while a group is up.
- [x] Receive keeps the group through pauses of up to 20 seconds, so the QR code stays valid.
- [x] iPhone ↔ Android over the QR‑joined network: about 12.5 MB/s iPhone → Poco and 6.5 MB/s back for 50 MB.
- [ ] Mac → Android over the joined network.

Not possible on a free Apple developer account: joining Wi‑Fi from inside the app needs the Hotspot Configuration capability, which personal teams can't use. An in‑app scanner that joins by itself, and a one‑time pass in the QR code for Contacts mode, wait for a paid account.

## Milestone 5: polish

- [ ] Multipeer Connectivity (after the contest). iPhone ↔ iPhone needs a second iPhone to test, and iPhone ↔ Mac needs a native bridge because the desktop app runs on the JVM. Until then, Apple devices need a shared Wi‑Fi or an Android phone's QR network to reach each other.

- [ ] Keep transfers running in the background.
- [ ] Resume interrupted transfers.
- [ ] Tap phones together to connect. A preview in Settings detects a tap of the top edges (long‑axis jolt, as in “The shortest way between two phones”); connecting by tap is not built yet. The iPhone gives apps only ~100 Hz of accelerometer data, too slow to catch most knocks.
- [ ] Wi‑Fi Aware on phones that have it.
- [ ] Bluetooth LE discovery (Kable 0.46.0 for scanning; advertising needs platform code).

## Other gaps

- [x] Share typed text: shown on the receiving device with Copy, never saved as a file.

- [x] Android sends files named `photopicker-….jpg`. Now `IMG_/VID_<date taken>`; the photo picker never reveals real names.
- [x] The iPhone appears as just "iPhone". Now its model, e.g. "iPhone 13".
- [x] The History icon is guessed from the file name. Now picked by file type, with thumbnails for photos and videos.
- [x] Desktop always calls itself a laptop. Now a laptop only when it has a battery.
- [x] The Mac app needs `brew install libsodium`. It never did: the bindings ship libsodium for every desktop OS, and the Homebrew path is gone.
- [ ] Android 17's local‑network permission isn't handled.
