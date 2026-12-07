# ShareKit

Private, encrypted file sharing between nearby devices — Android, iPhone, Mac and Windows — written once in Kotlin Multiplatform.

Pick photos or files, choose a nearby device, compare a 6‑digit code on both screens, and the files go straight from one device to the other. Nothing passes through a server and no internet connection or account is needed. Devices on the same Wi‑Fi find each other automatically, and Android phones can also connect directly over Wi‑Fi Direct with no shared network at all. Every transfer is end‑to‑end encrypted.

## Features

- **Send and receive across platforms**: Android ⇄ iPhone ⇄ desktop, in any direction.
- **Zero setup discovery**: devices announce themselves with mDNS/DNS‑SD (Bonjour) and appear automatically in the device list.
- **No shared network needed between Android phones**: the receiving phone hosts its own Wi‑Fi Direct group and advertises it over Wi‑Fi Direct service discovery; the sender joins it and transfers at full Wi‑Fi speed (≈25 MB/s measured phone to phone).
- **iPhones and computers without a shared network too**: while receiving, the Android phone shows a standard Wi‑Fi QR code for its group. The iPhone camera joins it in one tap (a computer joins from its Wi‑Fi menu with the password shown), and ShareKit finds the phone as on any network.
- **End‑to‑end encryption**: every session uses fresh X25519 keys and XChaCha20‑Poly1305; each device has a long‑term Ed25519 identity.
- **Verification code**: both screens show the same 6‑digit code derived from the handshake, so you can tell you're connected to the right device.
- **Trusted devices**: after you compare the code once, a device is remembered by its identity key and skips the code next time. If its key changes, ShareKit warns you, and the sender stops before offering any files. With "Who can send to you" set to Contacts, only trusted devices can send.
- **Accept before anything is saved**: the receiver sees who is sending what and accepts or declines.
- **Integrity checked**: every file is hashed with BLAKE2b while streaming; a damaged file is discarded instead of saved.
- **Share text too**: type or paste a link, address or note; the other device shows it with a Copy button and never saves it as a file.
- **Live progress and history**: progress on both sides, and a history of finished transfers that is kept between launches, with thumbnails for photos and videos; tap an entry to open the file.
- **Device names and settings**: rename the device from Settings; the new name reaches nearby devices straight away.
- **Adaptive UI**: one Compose Multiplatform UI with light/dark themes that adapts from phones to desktop windows.
- **Knock to connect (preview)**: an opt-in setting that detects two phones' top edges being tapped together, using a jolt along the phone's long axis. Connecting by tap isn't built yet, and iPhones only give apps about 100 accelerometer readings a second, too few to catch most knocks.

## Screenshots

Recorded on a Redmi Note 10 Pro (sender, light theme) and a POCO F4 (receiver, dark theme).

| Sending | Receiving | Second time: trusted |
|:---:|:---:|:---:|
| <img src="docs/screenshots/send-code.png" width="220" alt="Sender showing the 6-digit verification code"> | <img src="docs/screenshots/receive-code.png" width="220" alt="Receiver asking to accept, with the same code"> | <img src="docs/screenshots/receive-trusted.png" width="220" alt="Receiver showing Trusted device instead of a code"> |
| **Device list** | **Text with Copy** | **No shared Wi‑Fi? Scan to join** |
| <img src="docs/screenshots/device-picker.png" width="220" alt="Device list marking the POCO F4 as trusted"> | <img src="docs/screenshots/text.png" width="220" alt="Received text shown with a Copy button"> | <img src="docs/screenshots/receive-qr.png" width="220" alt="Wi-Fi QR code for the phone's Wi-Fi Direct network"> |
| **History** | **Settings** | |
| <img src="docs/screenshots/history.png" width="220" alt="History with thumbnails"> | <img src="docs/screenshots/settings.png" width="220" alt="Settings with rename, trusted devices and knock preview"> | |

## Architecture

```
androidApp / iosApp / desktopApp   thin platform entry points
shared                             root navigation (Decompose) and DI (Koin)
feature/*                          send, receive, history, settings, welcome screens
ui/*                               design system, shared components, modifiers
data                               repositories, storage, platform glue for transfers
transfer/engine                    sessions: handshake, offer/accept, streaming, verification
transfer/transport                 TCP connections, LAN discovery per platform, Wi‑Fi Direct on Android
transfer/protocol                  message types and CBOR framing
transfer/crypto                    libsodium wrappers (identity, key agreement, streams, hashing)
core                               shared utilities
```

The transfer stack is layered so each part can be tested on its own. The engine depends only on a `Transport` interface; tests run it over an in‑memory transport and over real TCP sockets. A shared `CombinedTransport` runs LAN and Wi‑Fi Direct side by side, lists a device once even when it is reachable both ways, prefers LAN and falls back to Wi‑Fi Direct, and keeps LAN working if Wi‑Fi Direct is unavailable or its permission is denied.

About **88% of the Kotlin code lives in `commonMain`** and is shared by every platform. Platform code is limited to service discovery (Android `NsdManager`, Apple Bonjour `NSNetService`, JmDNS on desktop), Android's Wi‑Fi Direct group setup (which reuses the shared TCP layer), where received files are stored (Android `MediaStore`, iOS app Documents, desktop Downloads folder) and app entry points.

### How a transfer works

1. **Discover**: the receiver advertises `_sharekit._tcp` with its device id, name and type, on the local network and, on Android, over Wi‑Fi Direct together with the name and password of a Wi‑Fi Direct group it hosts. The sender lists what it finds; for a Wi‑Fi Direct peer it joins that group first. The group password only grants a link: everything sent over it is still end‑to‑end encrypted and verified with the code below.
2. **Handshake**: both sides exchange their identity key and a fresh ephemeral key, derive session keys with X25519 (`crypto_kx`), and open two XChaCha20‑Poly1305 secret streams. Each side then signs the handshake transcript with its Ed25519 identity key, proving it owns that identity. The 6‑digit verification code is derived from the same transcript, so a man‑in‑the‑middle would produce different codes on the two screens.
3. **Offer**: the sender lists file names, sizes and types. The receiver accepts or declines.
4. **Stream**: files are sent in 256 KiB encrypted chunks. The receiver writes to a temporary file, checks the BLAKE2b hash at the end, and only then moves the file into place.

### Libraries

Compose Multiplatform, Decompose, Koin (with compiler plugin), Ktor network sockets, kotlinx.serialization (CBOR), kotlinx.coroutines, kotlinx‑io, kotlinx‑datetime, FileKit (system file pickers), multiplatform libsodium bindings, JmDNS, Haze, FlowExt.

## Requirements

- JDK 21
- Android Studio (latest stable) or IntelliJ IDEA with the Kotlin Multiplatform plugin
- For iOS: a Mac with Xcode 27, and an iOS 18.2+ device or simulator
- No native setup on any desktop OS: the libsodium bindings ship libsodium for macOS (Intel and Apple silicon), Windows and Linux
- Android SDK: Android Studio sets it up; for the command line, set `ANDROID_HOME` or add `sdk.dir` to `local.properties`

No API keys, accounts, servers or other services are needed: devices talk to each other directly, and everything runs from a fresh clone.

## Run it

### Android (9.0 / API 28+; Wi‑Fi Direct needs Android 10+)

```bash
./gradlew :androidApp:installDebug
```

or run the `androidApp` configuration from Android Studio. On first launch ShareKit asks for the **Nearby devices** permission (Android 13+) or **precise location** (Android 10–12, where Location must also be switched on); both are only used for Wi‑Fi Direct. If you decline, sharing over Wi‑Fi still works.

### Desktop (macOS; Windows and Linux builds use the same code)

```bash
./gradlew :desktopApp:run
```

### iOS

1. Copy your Apple team ID into a local, git‑ignored config file:

   ```bash
   echo "TEAM_ID=YOUR_TEAM_ID" > iosApp/Configuration/Config.local.xcconfig
   ```

   A free personal team works for running on your own device; the simulator needs no team.
2. Open `iosApp/iosApp.xcodeproj` in Xcode, pick a simulator or your iPhone, and press Run.
3. On first launch, allow **Local Network** access so ShareKit can find nearby devices.

## Try it

Put two devices on the **same Wi‑Fi network** (no internet access required), or run the desktop app plus one phone. To try the offline mode, use **two Android phones that are not connected to any Wi‑Fi network**, with Wi‑Fi still switched on.

1. On the receiving device, open **Receive**. It shows that it is waiting for files.
2. On the sending device, open **Send**, tap **Photos & videos** or **Files**, and pick one or more items.
3. Tap **Choose device** and select the receiver from the list.
4. Check that the 6‑digit code matches on both screens, then tap **Accept** on the receiver.
5. Watch progress on both sides. Received files land in:
   - Android: `Download/ShareKit`
   - iOS: Files app → On My iPhone → ShareKit
   - Desktop: `~/Downloads/ShareKit`
6. Open **History** to see the finished transfer.

Large files work too — a 200 MB file between a Mac and an Android phone transfers at full Wi‑Fi speed (≈23 MB/s on our test network).

## Tests

```bash
./gradlew :transfer:crypto:jvmTest :transfer:protocol:jvmTest :transfer:engine:jvmTest
```

These cover the crypto primitives (including tamper detection), message encoding, the full engine flow over an in‑memory transport (delivery of multiple files, matching codes, decline, sender cancelling midway) and a 3 MB transfer over real TCP sockets.

## Roadmap

Android phones connect without a shared network over Wi‑Fi Direct, and iPhones and computers join an Android phone's group from its QR code. Next:

- Multipeer Connectivity between Apple devices. Today an iPhone and a Mac, or two iPhones, need a shared Wi‑Fi or an Android phone's QR network to reach each other
- An in‑app QR scanner that joins the network by itself (needs Apple's Hotspot Configuration capability, which free developer accounts don't have)
- Wi‑Fi Aware on phones that support it, and Bluetooth LE discovery
- Resuming interrupted transfers
- Storing identity keys in Android Keystore / Apple Keychain

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE).
