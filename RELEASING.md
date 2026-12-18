# Releasing a signed APK

You do this once, then every release is one tag.

## 1. Create the signing key (once)

Run in a folder **outside** this project:

```bash
keytool -genkeypair -v -keystore pixel-pigeon.jks -alias pigeon -keyalg RSA -keysize 4096 -validity 10000
```

Choose a strong password and **back up the file and password**. If you lose them, you cannot update the app for people who already installed it. Never commit them.

## 2. Turn the key into text

PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("pixel-pigeon.jks")) | Set-Clipboard
```

## 3. Add four secrets on GitHub

Repository → **Settings → Secrets and variables → Actions → New repository secret**

| Name | Value |
|---|---|
| `KEYSTORE_BASE64` | the text from step 2 |
| `SIGNING_STORE_PASSWORD` | the keystore password |
| `SIGNING_KEY_ALIAS` | `pigeon` |
| `SIGNING_KEY_PASSWORD` | the key password (same as the store password unless you set another) |

## 4. Release

```bash
git tag v0.1.0
git push origin v0.1.0
```

The **Release** workflow tests, builds, checks permissions, signs, and publishes `pixel-pigeon-v0.1.0.apk` with its SHA-256 on the Releases page.

## Test builds

Every push to `main` runs **Build APK** and replaces the pre-release called **Latest test build**. Its download link never changes:

`https://github.com/YOUR-USERNAME/pixel-pigeon/releases/download/test-build/pixel-pigeon.apk`

Without the four secrets above, each build has a new throwaway key, so uninstall the old app before installing a newer one. With the secrets, updates install over the top.
