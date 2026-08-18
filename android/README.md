# android

Kotlin + Compose app + Glance widgets that control the FeatherS2 Neo over
the wire protocol in [`../docs/protocol.md`](../docs/protocol.md).

> **Current status:** task #10 done — project scaffold builds and launches a
> placeholder screen with the Anvil dark color scheme. Tasks #11–#18 flesh
> out the real screens, theme, and widgets.

## First-run

The scaffold ships without the binary `gradle-wrapper.jar` (this repo's
agent setup can't write binaries). Two ways to materialize it:

1. **Android Studio** (easiest): `File → Open…` → pick the `android/`
   directory. Android Studio offers to install the matching Gradle version
   and writes the wrapper jar on first sync.
2. **Local Gradle install**: from the `android/` directory, run
   `gradle wrapper --gradle-version 8.11.1`. Then commit
   `gradle/wrapper/gradle-wrapper.jar`, `gradlew`, and `gradlew.bat`.

Once the wrapper exists:

```
cd android
./gradlew assembleDebug          # build the debug APK
./gradlew installDebug           # build + install on a connected device
```

The placeholder MainActivity renders a single centered label on a navy
background — confirms the theme stub is wired up and the project compiles.

## Stack

- Kotlin, Jetpack Compose, Material 3
- min SDK 26 (Android 8.0)
- Retrofit + OkHttp + kotlinx.serialization for the HTTP client
- DataStore (preferences) for persisted host + user prefs
- NsdManager for mDNS discovery
- Glance for widgets (2×2 and 4×1)

## Module layout (planned)

```
android/
├── app/                    Main app module
│   ├── src/main/java/...
│   │   ├── ui/             Compose screens (discovery, home, settings)
│   │   ├── ui/components/  LedMatrix, ModeButton, ColorPicker
│   │   ├── ui/theme/       AnvilColors, AnvilTypography, AnvilShapes
│   │   ├── data/           DeviceApi (Retrofit), StateRepository, DataStore
│   │   ├── discovery/      NsdManager wrapper
│   │   └── widget/         Glance widgets (2×2, 4×1)
│   └── src/main/res/
└── build.gradle.kts
```

## Branding

- App icon: derived from `anvil_design/project/assets/anvil-icon-teal.png`.
- Fonts: Space Grotesk + JetBrains Mono via downloadable-fonts (Google Fonts
  provider), with `system-ui` / `monospace` fallbacks.
- Colors: imported from `design/project/tokens.css` as Compose `Color` constants.
