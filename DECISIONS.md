# Decisions

| Decision | Why |
|---|---|
| Built locally with JDK 21 and command-line SDK; CI uses JDK 17 | JDK 21 was already installed. Both compile to Java 17 bytecode. |
| AGP 9.5.3, Kotlin 2.5.0, Gradle 9.9.4, CameraX 1.7.0, ML Kit 17.3.0 | Latest stable versions in the official repositories on 2026-12-18. |
| `compileSdk 37.2`, `targetSdk 37`, `minSdk 26` | Current Compose requires compile SDK 37.1 or newer. |
| ML Kit's network permissions and its log transport discovery service are removed in the manifest | The bundled library declares `INTERNET`/`ACCESS_NETWORK_STATE` for usage logging. Without a registered backend it has nowhere to queue logs, and without the permission nothing can leave the phone. CI checks the built APK. |
| ARM ABIs only (`arm64-v8a`, `armeabi-v7a`), one universal APK | Keeps the download near 11 MB and gives non-technical users a single file. |
| QR error correction level L | Screens are clean sources; larger modules help weak cameras more than extra redundancy. Revisit after field tests. |
| SharedPreferences instead of DataStore; AppCompat stores the language | Three small settings do not justify another library. |
| No navigation library or icon library | Eight screens and ten icons; keeps the APK small. |
| Manifest is validated strictly and file size is capped at 8 MB (warning above 2 MB) | A receiver must not be crashed or filled up by a hostile code. |
| On hash mismatch all pieces are discarded and scanning restarts | A wrong piece cannot be identified, and duplicates would otherwise be ignored forever. |
| Bricolage Grotesque (OFL) for headings; Urdu uses the system Nastaliq font | A distinct voice for about 400 KB; no Latin font covers Urdu well. |
| Added from the "could have" list: emergency note; from "should have": share target and ZIP bundling | Cheap, and the emergency note directly serves SDG 11 and 13. |
| Fountain repair codes (random XOR over GF(2), solved by elimination) added after field test 1 | A 207-piece transfer stuck with 8 pieces missing. Pieces are still sent in order first; repair codes follow. Solving is limited to 2,048 missing pieces. |
| "Send a smaller copy" for photos (1280 px, JPEG 70) | A 3.85 MB photo needed 25 minutes per pass in testing. |
| Locked transfers use manifest version 2: name, type, size and hash travel inside the ciphertext. Passphrases need 8+ characters. | A filmed screen allowed confirming guesses about the file and guessing short passphrases offline. |
| Warning before saving apps and scripts; text-direction characters stripped from names | A received file may come from a stranger. |
| Not built: binary frames, history, Bluetooth or Wi-Fi modes | Cut to protect testing time; Wi-Fi would require the internet permission. |
