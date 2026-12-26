# Prism OS Launcher

Prism is an Android launcher and desktop-style Home experience. It includes Prism Modes, Home Studio, widget placement, notification and Control Centre surfaces, wallpaper themes, and Prism AI.

## Build

Requirements: Android SDK for API 36, JDK 17, and the Gradle wrapper included in this repository.

```bash
./gradlew testDebugUnitTest assembleDebug --console=plain
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Prism AI: strictly on-device

Prism AI uses a deterministic on-device intent engine, user-taught shortcuts, and a local routine parser. It does not use a cloud model, provider API, account, API key, or network connection. Learned shortcuts are stored locally in app preferences.

The AI can only invoke explicitly supported Prism launcher actions and Android Settings screens. Mode changes and multi-step routines that change modes require confirmation. Unsupported commands are rejected rather than being passed to a shell, arbitrary intent handler, or remote model.

## Project scope

Prism remains a launcher app at this stage. ROM integration, privileged controls, full-device OTA, recovery, backup, and device flashing are separate workstreams and are not performed by this launcher build.
