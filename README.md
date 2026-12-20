# Basic Launcher

A minimal Android home screen written from scratch in Java: no third-party libraries,
no AndroidX, no layout XML, no template code. One `Activity`, hand-built views, one
`BaseAdapter`, and a `SharedPreferences` settings store.

## What it does

**Home screen**
- Live clock widget (`HH:mm` or 12-hour, follows the system setting) and date.
- Paged workspace: 4 or 5 columns, 4 rows per page, A-Z sorted app grid.
- Page indicator dots; swipe left/right to change page.
- Swipe up anywhere on the home screen (or tap the dock button) to open the app drawer.
- Dock with Phone, Messages, Browser, Camera (resolved from the system intents) plus the
  app-drawer button.
- Long-press a home icon: Remove from home / App info / Uninstall.
- Long-press the clock widget (or an empty spot): App drawer / Home settings / Change wallpaper.
- "+ Add" tile at the end of the last page when it has room.

**App drawer**
- Slide-up overlay with live search and a 5-column grid of every installed app.
- Long-press an app: Add to home / App info / Uninstall.
- Swipe down (when scrolled to top) or press Back to close.
- "Settings" entry in the drawer header.

**Settings**
- Grid columns: 4 or 5.
- Show app labels (on/off).
- Show clock widget (on/off).
- Gradient theme: Midnight, Ocean, Sunset, Forest, Graphite.
- Wallpaper image picker (system document picker, persisted URI) with a gradient tint;
  Remove button to go back to the gradient.
- Reset home screen to the default first page.
- Default launcher status and a button that opens the system Home settings.
- About.

## Build

Built in CI on every push to `main`:

    .github/workflows/build.yml

Steps: JDK 17, preinstalled Android SDK (installs platform 34 + build-tools 34.0.0),
Gradle 8.7, `gradle assembleDebug`, uploads `basic-launcher-debug` artifact.

Local build (JDK 17 + Android SDK 34):

    gradle assembleDebug

Output: `app/build/outputs/apk/debug/app-debug.apk`

## Install

    adb install -r app-debug.apk
    adb shell cmd package set-home-activity com.imbaconre.basiclauncher/.MainActivity

Revert to the previous launcher:

    adb shell cmd package set-home-activity ginlemon.flowerfree/ginlemon.flower.HomeScreen

## Layout

    app/src/main/java/com/imbaconre/basiclauncher/MainActivity.java   home, drawer, settings UI
    app/src/main/java/com/imbaconre/basiclauncher/Prefs.java          settings + home layout storage
    app/src/main/java/com/imbaconre/basiclauncher/AppEntry.java       app record
    app/src/main/AndroidManifest.xml                                   HOME intent filter, <queries>
    app/src/main/res/values/styles.xml                                 Material theme, accent #7C8CFF
    app/src/main/res/drawable/ic_launcher_foreground.xml               hand-drawn vector icon
    app/src/main/res/drawable/ic_drawer.xml                            hand-drawn drawer glyph
    app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml                 adaptive icon wrapper
