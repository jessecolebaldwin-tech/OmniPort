# OmniPort

OmniPort is an Android app (v2.0-OTG-Host) that turns a phone into a USB OTG ADB host.

Connect a target Android device over USB OTG, and OmniPort handshakes ADB over USB, then shows the target's manufacturer, model, Android version, serial, IMEI, and Knox warranty bit.

It can also:

- Push and install an APK to the target device over OTG
- Remotely launch Samsung hidden menus on the target (`*#0*#` hardware test, `*#0808#` USB mode)

## Details

- Package: `com.bloodrakestudios.omniport`
- Min SDK 26, target / compile SDK 34
- Kotlin, Android Gradle Plugin 8.5.2
- USB ADB transport via a vendored copy of dadb 1.2.7 in the `:dadb` module (see `dadb/README.md`)

## Build

Pushing to `main` runs `.github/workflows/build-apk.yml`, which builds a debug APK with JDK 17 / Gradle 8.7 (generating the Gradle wrapper if it is missing) and uploads it as an artifact.
