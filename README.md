# Basic Launcher

An iOS-style Android home screen written from scratch in Java: no third-party libraries,
no AndroidX, no layout XML, no template code. One `Activity`, hand-built views, one
reusable `BaseAdapter`, and a `SharedPreferences` store. Launcher only: no Control Center,
no Notification Center, no widgets.

## What it does

**Home screen**
- Edge-to-edge full screen: wallpaper and every layer draw behind the real system status bar
  and navigation bar; content is inset using window insets and the system status bar icons
  switch between light and dark ink based on the wallpaper (or Settings theme).
- Interactive paged 4 x 6 app grid (24 apps per page): pages follow your finger, rubber-band
  at the ends and snap with a decelerating animation. Swipe left past the last page to slide
  into the **App Library**; swipe right there to slide back. Page dots sit above the Search
  pill and track the active page. Rows are evenly distributed between the status bar and dock.
- Swipe down anywhere on the home screen, or tap the **Search** pill, to open **Spotlight**.
- Translucent **dock** with Phone, Browser, Messaging, Camera (resolved from system
  intents, filled up to 4 from installed apps) in a Liquid Glass capsule.
- **Liquid Glass (iOS 26/27 style)** hand-written in `Glass.java`: every glass surface
  (dock, Search pill, App Library cards, Spotlight field, folder, context menu, Done pill,
  Settings tabs and slider) samples the blurred wallpaper behind its live on-screen position,
  adds vibrancy, a slight lens zoom, a tint layer, a top sheen, a dark outer edge and a
  bright inner rim. On Android 12+ the wallpaper itself is also blurred with `RenderEffect`
  while overlays or the App Library are open.
- **Squircle icons** (continuous-curve superellipse) with a glass top sheen and inner edge
  highlight, plus **Icon Style** (Default / Dark / Tinted) applied everywhere.
- **Liquid Glass slider** in Settings: 0% = ultraclear, 50% = iOS default, 100% = fully
  tinted; changes every glass surface live while dragging.
- Press feedback: icons scale down on touch and spring back.
- Animated overlays: Settings slides up, Spotlight drops in, folders and context menus
  scale in, jiggle mode pops in the Done button.
- Long-press an app: Remove from Home / Add to Home Screen / App Info / Uninstall /
  Edit Home Screen.
- Long-press the Search pill, page dots or dock to enter jiggle mode: icons wiggle, a
  minus badge removes apps, **Done** exits.
- **Launcher Settings** gear icon is a built-in entry on the home screen, in the App
  Library and in Spotlight.

**Spotlight**
- Glass search field with Cancel button; live filtering of every app by name.
- Empty query shows up to 8 Siri Suggestions ordered by how often you launch apps.
- Tap an app to launch it; long-press for the context menu.

**App Library**
- Two-column grid of frosted category cards: Suggestions, Social, Games, Entertainment,
  Creativity, Productivity, Utilities, Other.
- Each card shows a 3 x 3 preview (up to 8 icons plus a "+N" tile); tap a card to open a
  folder overlay with every app in that category.
- Suggestions card orders apps by launch frequency.

**Settings** (iOS-style grouped cards over a translucent blurred sheet)
- Dark Appearance, Icon Size (Default / Large), Icon Style (Default / Dark / Tinted),
  Liquid Glass slider (ultraclear to fully tinted), Show App Labels, Show Search Pill,
  Show Page Dots. Segmented tabs and the slider sit on live glass backdrops.
- Wallpaper: 7 hand-drawn gradient wallpapers (Sky, Dune, Ocean, Aurora, Midnight,
  Blush, Graphite) with selected ring, plus **Choose from Photos** (system document
  picker, persisted URI) and Remove Photo. Status bar ink and icon labels adapt to
  wallpaper luminance.
- Reset Home Layout, Apps on Home count.
- Default Launcher status with Home Settings shortcut.
- About.

## Build

Built in CI on every push to `main`:

    .github/workflows/build.yml

Steps: JDK 17, preinstalled Android SDK (installs platform 34 + build-tools 34.0.0),
Gradle 8.7, a fixed debug keystore so debug builds keep the same signature,
`gradle assembleDebug`, uploads the `basic-launcher-debug` artifact.

Local build (JDK 17 + Android SDK 34):

    gradle assembleDebug

Output: `app/build/outputs/apk/debug/app-debug.apk`

## Install

    adb install -r app-debug.apk
    adb shell cmd package set-home-activity com.imbaconre.basiclauncher/.MainActivity

Revert to the previous launcher:

    adb shell cmd package set-home-activity ginlemon.flowerfree/ginlemon.flower.HomeScreen

## Layout

    app/src/main/java/com/imbaconre/basiclauncher/MainActivity.java    home, pages, dock, App Library, Spotlight, folders, context menu, jiggle, gestures
    app/src/main/java/com/imbaconre/basiclauncher/Pager.java         hand-written horizontal pager (drag, fling, rubber-band, snap animation)
    app/src/main/java/com/imbaconre/basiclauncher/SettingsPanel.java  iOS-style Settings UI builder
    app/src/main/java/com/imbaconre/basiclauncher/Drawables.java     gradient wallpapers, rounded icon wrapper, gear icon
    app/src/main/java/com/imbaconre/basiclauncher/Prefs.java         settings, home layout, usage counters
    app/src/main/java/com/imbaconre/basiclauncher/AppEntry.java      app record
    app/src/main/AndroidManifest.xml                                  HOME intent filter, <queries>
    app/src/main/res/values/styles.xml                                Material no-action-bar theme, accent #007AFF
    app/src/main/res/drawable/ic_search.xml                           hand-drawn vector icons
    app/src/main/res/drawable/ic_mic.xml
    app/src/main/res/drawable/ic_chevron_right.xml
    app/src/main/res/drawable/ic_launcher_foreground.xml              hand-drawn app icon
    app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml                adaptive icon wrapper
