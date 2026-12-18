<img src="docs/logo.svg" width="96" alt="Pixel pigeon logo">

# Pixel Pigeon

**Files by pixel post.** Share files with no internet.

Pixel Pigeon is an Android app that moves a small file from one phone to another with **no internet, no Bluetooth, no cable and no server**. One screen plays a looping stream of QR codes; the other phone's camera collects them, rebuilds the file and proves it is intact with a SHA-256 hash.

The old way to send a message with no infrastructure was a carrier pigeon. This one carries files as pixels. (For the standards-minded: [RFC 1149](https://www.rfc-editor.org/rfc/rfc1149).)

<p>
<img src="docs/screenshots/home.png" width="190" alt="Home screen with Release the pigeon and Catch the pigeon">
<img src="docs/screenshots/send.png" width="190" alt="Sending screen showing a QR code">
<img src="docs/screenshots/verified.png" width="190" alt="Received file stamped Verified">
<img src="docs/screenshots/urdu.png" width="190" alt="Home screen in Urdu, right to left">
</p>

_Screenshots are from the release build on a virtual phone._

## Why

A data plan should not decide who gets information. Pixel Pigeon is for people who are online badly or not at all: expensive mobile data, flood or outage zones, crowded exam-week networks, places with no coverage.

| SDG | Target | Intended contribution |
|---|---|---|
| **9** Industry, innovation and infrastructure | 9.c, access to information and communications technology | Moves information where there is no working internet |
| **10** Reduced inequalities | 10.2, inclusion of all | Needs no data plan; runs on Android 8.0 and newer |
| **11** Sustainable cities and communities | 11.5, people affected by disasters | Neighbours can pass on meeting points and contacts when networks fail |
| **13** Climate action | 13.1, resilience to climate-related hazards | A fallback for flood and heat seasons |
| **4** Quality education | Goal level | Students share notes without spending data |

These describe **intended use**. Measured results are below, and only measured results.

## Features

- Send files (several become one ZIP), typed notes, or anything from Android's share sheet
- Receive with live progress, a map of pieces still missing, and a hash check before anything is saved
- Optional passphrase encryption (AES-256-GCM, PBKDF2, 8 characters or more) that also hides the file name, type and hash
- A warning before saving a received app or script
- Emergency note template for your own contacts and meeting point
- Fountain-code repair, so missed codes do not stall a transfer
- Optional smaller copy of photos before sending
- Adjustable speed and piece size, torch, tap to focus
- English and Urdu (right to left), TalkBack labels, light and dark themes
- Self-test with a copyable throughput report

## Privacy, and how to check it

The app **has no internet permission**, so Android will not let it open a network connection.

- On the phone: *Settings → Apps → Pixel Pigeon → Permissions* lists only **Camera**.
- On the APK: `bash ci/check-permissions.sh <file.apk>`. CI runs this on every build and release.

<img src="docs/screenshots/permissions.png" width="220" alt="Android permission screen listing only Camera">

The barcode reader is Google's ML Kit (bundled, on-device). It ships with usage logging that would need the network; the app removes those permissions and the log transport's backend registration (see [the manifest](app/src/main/AndroidManifest.xml)).

## Limits

- **Slow by design.** Good for text, PDFs and small images; best under 300 KB; hard limit 8 MB.
- **Android only.** No iPhone version.
- The receiver needs a working camera.
- Anyone who can see the sender's screen can record the codes. Use a long passphrase for sensitive files; only the approximate size stays visible then, and a weak passphrase can still be guessed from a recording.
- Progress is lost if Android closes the app mid-transfer.

## Measured results

Version 0.2.0, Google Pixel 7 Pro sending to Xiaomi Redmi 13C, 500-byte pieces, one run each. All arrived with a matching SHA-256.

| File | Time | Speed |
|---|---|---|
| 47.2 KB, passphrase-locked | 18.3 s | 2.57 KB/s |
| 82 KB (2.03 MB photo sent as a smaller copy) | 35.4 s | 2.32 KB/s |
| 200.7 KB JPG | 90.2 s | 2.23 KB/s |
| 217.8 KB | 98.6 s | 2.21 KB/s |

These come from one phone pair; light and distance were not recorded. All transfers, including failures, are in [FIELD_TESTS.md](FIELD_TESTS.md).

| File | Phones | Success | Time | Throughput |
|---|---|---|---|---|
| 20 KB | | | | |
| 100 KB | | | | |
| 500 KB | | | | |

## Install

Download the APK from **Releases** and follow [INSTALL.md](INSTALL.md).

## How it works

```
file ─ SHA-256 ─ gzip ─ (encrypt) ─ cut into pieces ─▶ QR, QR, QR … in a loop
                                                             │ camera
saved file ◀─ hash matches ─ gunzip ◀─ (decrypt) ◀─ join ◀───┘
```

Frames are plain text: `R1M.<session>.<manifest>`, `R1D.<session>.<index>.<bytes>` and `R1F.<session>.<seed>.<bytes>`. The manifest repeats every eight frames so a receiver can join at any moment. The sender shows every piece once, then **repair codes** (a fountain code): each is the XOR of a random half of the pieces, so almost any new one fills a gap and the receiver never waits for one particular code. No reply channel is needed. Files over 2,048 pieces alternate between pieces and repair codes.

## Build

JDK 17+ and the Android SDK (platform 37.2). No Android Studio needed.

```bash
./gradlew :core:test            # protocol tests, plain JVM
./gradlew :app:assembleDebug    # test APK
```

`core/` is pure Kotlin (protocol, compression, crypto); `app/` is the Android interface. Releases: [RELEASING.md](RELEASING.md). Choices and why: [DECISIONS.md](DECISIONS.md).

## Licence

[MIT](LICENSE). Heading font: Bricolage Grotesque, [SIL OFL](docs/licenses/BricolageGrotesque-OFL.txt).
