# ShareKit

Private, encrypted file sharing between nearby devices — Android, iPhone, Mac and Windows — written once in Kotlin Multiplatform.

Pick photos or files, choose a nearby device, compare a 6‑digit code on both screens, and the files go straight from one device to the other. Nothing passes through a server and no internet connection or account is needed: devices find each other on the local network and talk directly, end‑to‑end encrypted.

## Features

- **Send and receive across platforms**: Android ⇄ iPhone ⇄ desktop, in any direction.
- **Zero setup discovery**: devices announce themselves with mDNS/DNS‑SD (Bonjour) and appear automatically in the device list.
- **End‑to‑end encryption**: every session uses fresh X25519 keys and XChaCha20‑Poly1305; each device has a long‑term Ed25519 identity.
- **Verification code**: both screens show the same 6‑digit code derived from the handshake, so you can tell you're connected to the right device.
- **Accept before anything is saved**: the receiver sees who is sending what and accepts or declines.
- **Integrity checked**: every file is hashed with BLAKE2b while streaming; a damaged file is discarded instead of saved.
- **Live progress and history**: progress on both sides and a history of finished transfers.
- **Adaptive UI**: one Compose Multiplatform UI with light/dark themes that adapts from phones to desktop windows.

## Architecture

```
androidApp / iosApp / desktopApp   thin platform entry points
shared                             root navigation (Decompose) and DI (Koin)
feature/*                          send, receive, history, settings, welcome screens
ui/*                               design system, shared components, modifiers
data                               repositories, storage, platform glue for transfers
transfer/engine                    sessions: handshake, offer/accept, streaming, verification
transfer/transport                 TCP connections + service discovery per platform
transfer/protocol                  message types and CBOR framing
transfer/crypto                    libsodium wrappers (identity, key agreement, streams, hashing)
core                               shared utilities
```

The transfer stack is layered so each part can be tested on its own. The engine depends only on a `Transport` interface; tests run it over an in‑memory transport and over real TCP sockets.

About **88% of the Kotlin code lives in `commonMain`** and is shared by every platform. Platform code is limited to service discovery (Android `NsdManager`, Apple Bonjour `NSNetService`, JmDNS on desktop), where received files are stored (Android `MediaStore`, iOS app Documents, desktop Downloads folder) and app entry points.

### How a transfer works

1. **Discover**: the receiver advertises `_sharekit._tcp` with its device id, name and type. The sender browses and lists what it finds.
2. **Handshake**: both sides exchange their identity key and a fresh ephemeral key, derive session keys with X25519 (`crypto_kx`), and open two XChaCha20‑Poly1305 secret streams. Each side then signs the handshake transcript with its Ed25519 identity key, proving it owns that identity. The 6‑digit verification code is derived from the same transcript, so a man‑in‑the‑middle would produce different codes on the two screens.
3. **Offer**: the sender lists file names, sizes and types. The receiver accepts or declines.
4. **Stream**: files are sent in 256 KiB encrypted chunks. The receiver writes to a temporary file, checks the BLAKE2b hash at the end, and only then moves the file into place.

### Libraries

Compose Multiplatform, Decompose, Koin (with compiler plugin), Ktor network sockets, kotlinx.serialization (CBOR), kotlinx.coroutines, kotlinx‑io, kotlinx‑datetime, FileKit (system file pickers), multiplatform libsodium bindings, JmDNS, Haze, FlowExt.

## Requirements

- JDK 21
- Android Studio (latest stable) or IntelliJ IDEA with the Kotlin Multiplatform plugin
- For iOS: a Mac with Xcode 27, and an iOS 18.2+ device or simulator
- For the macOS desktop app: libsodium from Homebrew

  ```bash
  brew install libsodium
  ```

  If Homebrew lives somewhere other than `/opt/homebrew`, add `libsodium.path=<dir containing libsodium.dylib>` to `~/.gradle/gradle.properties`. Windows and Linux use the libsodium binaries bundled with the bindings.

## Run it

### Android (9.0 / API 28+)

```bash
./gradlew :androidApp:installDebug
```

or run the `androidApp` configuration from Android Studio.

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

Put two devices on the **same Wi‑Fi network** (no internet access required), or run the desktop app plus one phone.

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

ShareKit currently connects devices over a shared local network. Next:

- Direct device‑to‑device links when there is no shared network (Wi‑Fi Aware, Wi‑Fi Direct / hotspot, Bluetooth LE for discovery) and QR pairing
- Remembering trusted devices so the code check is needed only once
- Resuming interrupted transfers
- Storing identity keys in Android Keystore / Apple Keychain

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE).
