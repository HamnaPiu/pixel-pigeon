<img src="docs/logo.svg" width="96" alt="Pixel pigeon logo">

# Pixel Pigeon

**Files by pixel post.** Send a file from one Android phone to another with no internet.

**[⬇ Download the app (APK)](https://github.com/HamnaPiu/pixel-pigeon/releases/download/test-build/pixel-pigeon.apk)** · Android 8.0 or newer · about 12 MB · not for iPhone

## What it is

Pixel Pigeon moves small files between two phones with **no internet, no Bluetooth, no cable and no account**. One phone shows a stream of changing QR codes. The other phone watches with its camera, collects the pieces, rebuilds the file and checks that every byte matches.

The old way to send a message with no network was a carrier pigeon. This one carries files as pixels.

<p>
<img src="docs/screenshots/home.png" width="190" alt="Home screen with Release the pigeon and Catch the pigeon">
<img src="docs/screenshots/compose.png" width="190" alt="Preparing a note: speed choice and optional passphrase">
<img src="docs/screenshots/send.png" width="190" alt="Sending screen showing a QR code">
<img src="docs/screenshots/verified.png" width="190" alt="Received note stamped Verified">
</p>

## What it does

- **Sends files or typed notes.** Several files travel together as one ZIP. You can also share to the app from another app.
- **Shows progress** on the receiving phone, including which pieces are still missing.
- **Checks the file** with a SHA-256 hash before you can save it.
- **Recovers missed codes** with extra repair codes, so you don't wait for one particular code to come round again.
- **Locks a file with a passphrase** (optional). The name and contents are encrypted.
- **Shrinks large photos** (optional) so they arrive much sooner.
- **Warns you** before saving an app or script.
- **Keeps an emergency note** template for your contacts and meeting point.
- Works in **English and Urdu**, in light and dark.

<img src="docs/screenshots/urdu.png" width="190" alt="Home screen in Urdu, right to left">

_Screenshots are from a virtual phone._

## How to use it

### Install (both phones)

1. Open the [download link](https://github.com/HamnaPiu/pixel-pigeon/releases/download/test-build/pixel-pigeon.apk) in Chrome.
2. Open the downloaded file and allow installing from your browser when Android asks.

More detail, also in Urdu: [INSTALL.md](INSTALL.md). If you installed an earlier test build, uninstall it first.

### Send

1. Tap **Release the pigeon**.
2. Choose a file, or type a note.
3. Pick a speed: **Reliable**, **Normal** or **Fast**. Add a passphrase if the file is private.
4. Tap **Release the pigeon**. The codes start changing.

### Receive

1. Tap **Catch the pigeon** and allow the camera.
2. Point at the sender's codes and hold steady.
3. When **VERIFIED** appears, tap **Save file**.

**If it's slow or stuck:** use fullscreen on the sender, turn up its brightness, avoid glare, or choose **Reliable** (then tap **Reset** on the receiver).

## How it helps

A data plan or a working network should not decide whether you can share a document. Pixel Pigeon is meant for:

- **Students** passing notes when campus internet is unreliable or mobile data is expensive.
- **Places with weak or no coverage.**
- **Power cuts, floods or outages**, to pass on meeting points and contact numbers phone to phone.
- **Private sharing** between two people, without the file passing through any server.

These are intended uses. It has not yet been tried in a real emergency.

## What people said

Nine people tried the app and gave informal feedback. **All nine said they would use it with no internet.**

> "It's efficient for sharing important notes without the internet." (AK)

> "Yes since it's helpful with small files over no network." (OA)

> "Nothing, it was really easy to figure out" (OA)

> "it was actually fun to use" (MZ)

Five had no confusion. Four did, and the app was changed because of it:

| What confused people | What changed |
|---|---|
| Two sliders for speed and piece size | Replaced by **Reliable · Normal · Fast** |
| Why the code keeps changing, and what Pause does | A short explanation on the sending screen |

These changes were made after the feedback and have not been re-tested with the same people. Everything they said is in [FIELD_TESTS.md](FIELD_TESTS.md).

## Measured speed

Google Pixel 7 Pro sending to Xiaomi Redmi 13C, 500-byte pieces, one run each. The two photos were sent at 6 codes per second; the speed for the other two was not recorded. All arrived with a matching hash.

| File | Time | Speed |
|---|---|---|
| 47 KB, passphrase-locked | 18 s | 2.57 KB/s |
| 2 MB photo, sent as an 82 KB copy | 35 s | 2.32 KB/s |
| 201 KB photo | 90 s | 2.23 KB/s |
| 218 KB file | 99 s | 2.21 KB/s |

## Limitations

- **Slow.** Good for notes, documents and small images; best under 300 KB; the hard limit is 8 MB. A large video is not practical.
- **Android only.** It does not run on iPhone.
- **The receiver needs a working camera**, a steady hand and a readable screen. Glare and low brightness slow it down.
- **Anyone who can see the sending screen can record it.** Use a long passphrase for private files. The approximate size stays visible, and a weak passphrase can be guessed from a recording.
- **Progress is lost** if Android closes the app during a transfer.
- **Limited testing.** Two phone pairs. An early version got stuck at 99% on a file of about 200 KB; repair codes were added, but that pair of phones has not been re-tested. The **Fast** and **Reliable** settings have not yet been measured on real phones.
- **Test build.** Android shows a warning because it is installed outside the Play Store.

## Future work

- Faster transfers, for example by fitting more data into each code.
- Resume a transfer after the app is closed.
- Testing with more phones, especially older and low-cost ones, and in different light.
- An iPhone version, so both kinds of phone can exchange files.
- A permanently signed release, so updates install over the old version.
- A review of the Urdu wording by native readers, and more languages.
- Sessions with a local student or community group, to learn what they need.

## Privacy

The app **has no internet permission**, so Android does not let it open a network connection. The only permission is the **camera**. You can check this under *Settings → Apps → Pixel Pigeon → Permissions*, or on the APK with `bash ci/check-permissions.sh <file.apk>`, which runs on every build.

<img src="docs/screenshots/permissions.png" width="190" alt="Android permission screen listing only Camera">

## For developers

```
file ─ SHA-256 ─ gzip ─ (encrypt) ─ cut into pieces ─▶ QR, QR, QR …
                                                             │ camera
saved file ◀─ hash matches ─ gunzip ◀─ (decrypt) ◀─ join ◀───┘
```

The sender shows every piece once, then repair codes (a fountain code): each mixes a random half of the pieces, so almost any new one fills a gap and no reply channel is needed.

JDK 17+ and the Android SDK (platform 37.2); Android Studio is not required.

```bash
./gradlew :core:test            # protocol tests
./gradlew :app:assembleDebug    # test APK
```

`core/` is pure Kotlin (protocol, compression, encryption); `app/` is the Android interface. See [DECISIONS.md](DECISIONS.md) and [RELEASING.md](RELEASING.md).

## Licence

[MIT](LICENSE). Heading font: Bricolage Grotesque, [SIL OFL](docs/licenses/BricolageGrotesque-OFL.txt).
