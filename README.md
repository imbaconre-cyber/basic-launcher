# Basic Launcher

A minimal Android home screen written from scratch: one `Activity`, one hand-written
`BaseAdapter`, zero third-party libraries, no AndroidX, no layout XML, no template code.

## What it does

- Shows a live clock (`HH:mm`) and today's date at the top.
- Lists every installed app with a `MAIN`/`LAUNCHER` intent filter in a 4-column grid,
  sorted A-Z, icons pulled straight from `PackageManager`.
- Tap an icon to launch it.
- Long-press an icon for **App info** / **Uninstall**.
- Search field at the bottom filters the grid live.
- `Back` never leaves the home screen; it clears the search field instead.
- Registers as a `HOME` activity, so it can be selected as the default launcher.

## Build

The APK is built in CI on every push to `main`:

    .github/workflows/build.yml

Workflow steps: JDK 17, Android SDK (platform 34, build-tools 34.0.0), Gradle 8.7,
`gradle assembleDebug`, then uploads `basic-launcher-debug` as an artifact.

Local build (needs JDK 17 + Android SDK 34):

    gradle assembleDebug

Output: `app/build/outputs/apk/debug/app-debug.apk`

## Install

    adb install -r app-debug.apk
    adb shell cmd package set-home-activity com.imbaconre.basiclauncher/.MainActivity

Revert to the previous launcher:

    adb shell cmd package set-home-activity ginlemon.flowerfree/ginlemon.flower.HomeScreen

## Layout

    app/src/main/java/com/imbaconre/basiclauncher/MainActivity.java   all UI + app list logic
    app/src/main/AndroidManifest.xml                                   HOME intent filter, <queries>
    app/src/main/res/drawable/ic_launcher_foreground.xml               hand-drawn vector icon
    app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml                 adaptive icon wrapper
