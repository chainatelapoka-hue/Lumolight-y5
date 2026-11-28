# Lumolight

Minimal dark Material 3 flashlight and screen-light app for Android 8.1+ (minSdk 24).

## Features
- **Flashlight:** big ON/OFF toggle, brightness slider, strobe with speed control.
  - Android 13+: real torch strength via `turnOnTorchWithStrengthLevel`.
  - Below Android 13: pulse-width dimmer plus a Full-Screen Light shortcut.
- **Screen:** full-screen color presets, screen brightness slider (0.05–1.0), tap to hide controls.
- **Updates:** checks the latest GitHub release on launch and offers to install a newer build.

## Download
Always-latest APK:
`https://github.com/chainatelapoka-hue/Lumolight-y5/releases/latest/download/Lumolight.apk`

## Release flow
Every push to `main` builds an APK and publishes it as release `build-<run number>`
with the asset `Lumolight.apk`. The app compares its `versionCode` (the run number)
with the release tag.

### One-time setup (required for updates to install over each other)
Create a keystore once and add it as repository secrets, or each CI runner's debug key
will differ and Android will refuse the update.

```bash
keytool -genkeypair -v -keystore lumolight.jks -alias lumolight \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 lumolight.jks > lumolight.b64   # Linux; on macOS use: base64 -i lumolight.jks
```

Add these in Settings → Secrets and variables → Actions:
- `KEYSTORE_BASE64`: contents of `lumolight.b64`
- `KEYSTORE_PASSWORD`, `KEY_ALIAS` (`lumolight`), `KEY_PASSWORD`

Keep `lumolight.jks` safe. Losing it means existing installs can never be updated.

## Build locally
Open the project in Android Studio (Ladybug or newer, JDK 17) and run `app`, or:
```bash
gradle assembleRelease
```
