# iOS Launcher (Fossify + Liquid Glass)

An iOS-style Android launcher built by combining two open-source projects:

- **[Fossify Launcher](https://github.com/FossifyOrg/Launcher)** — the launcher
  core: View/canvas home grid, paging, drag & drop, folders, docked items,
  real Android widgets, app drawer, Room persistence. GPL-3.0 (see [LICENSE](LICENSE)).
- **[Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)**
  (`io.github.kyant0:backdrop` 1.0.6) — the liquid-glass effect engine
  (backdrop blur + refraction) used for the dock, drawer, search bar and
  the settings sliders. Apache-2.0 (see [THIRD_PARTY_KYANT_APACHE-2.0.txt](THIRD_PARTY_KYANT_APACHE-2.0.txt)).

This repo is based on the integration work in
[imbaconre-cyber/FossifyLiquidGlassLauncher](https://github.com/imbaconre-cyber/FossifyLiquidGlassLauncher),
renamed to `com.ioslauncher.home` with an iOS layer on top.

## Features

- **Liquid-glass dock** rendered by Kyant's backdrop engine behind Fossify's
  dock row, plus liquid-glass drawer background and search-bar capsule.
- **Liquid sliders** in settings (icon size 60–140%, dock icon count 3–7)
  built on Kyant's slider pattern (`FossifyLiquidSlider`).
- **Squircle icons by default** (continuous-curvature mask; circle/rounded
  square selectable in settings), icon-pack support via standard
  `appfilter.xml` themes.
- **iOS home-screen details:** 4×6 default grid, 4-icon dock, persistent
  page dots above the dock, frosted **Search pill** above the dock,
  **swipe-down Spotlight** search, soft label shadows.
- Real **Android widgets** (squircle-clipped), folders, hidden icons,
  wallpaper transparency, no ads/trackers.

API degradation is graceful: full glass refraction on API 33+, blur-only
on API 31–32, static tints below that. minSdk 26.

## Signing (important)

Releases are signed with the stable keystore committed at
`.signing/release.keystore` (alias `release`, password `android`), so
updates install cleanly over previous builds — no more
“signature mismatch” errors from ephemeral CI keys. Note the tradeoff:
the keystore lives in this public repo, so anyone can produce builds
signed with the same identity. That is fine for personal sideloading;
do not reuse this key for anything else.

## Build

JDK 17 + Android SDK 36, Gradle wrapper included:

```bash
./gradlew :app:assembleFossRelease
# APK: app/build/outputs/apk/foss/release/*.apk
```

GitHub Actions builds the signed, minified `foss` release on every push
and uploads it as the `ios-launcher-release` artifact; tagged releases
attach the same APK.

Install the APK, open it once, then set it as the default Home app
(Settings → Default apps → Home app).

Package: `com.ioslauncher.home` · minSdk 26 · compile/target SDK 36.
