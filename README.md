# TITO Linux OS Launcher

A custom Android home-screen launcher written in Kotlin with Material 3 Expressive styling. It opens Termux and drives a Kali NetHunter Rootless environment that the user installs separately. It does not bundle Kali, replace Android, provide a Linux kernel, or grant root access.

## What it does

- Can be selected as the Android home app. It declares `MAIN` with the `HOME` and `DEFAULT` categories, and also appears in the app drawer.
- Searches launchable apps and displays their real icons and labels from installed packages.
- Provides a Kali page with shortcuts for NetHunter Rootless setup, KeX, nmap, sqlmap, and Metasploit.
- Sends commands to Termux using its `com.termux.RUN_COMMAND` service, with a unique request code and a result callback.
- Includes local `help`, `status`, and `device` commands that show output before Termux is installed. Other non-interactive commands run through Termux and show returned output in the launcher.

## Termux and Kali setup

The launcher is only a front end. To use the Kali actions:

1. Install the NetHunter Store, then install Termux, NetHunter-KeX, and Hacker's Keyboard from the store.
2. Open Termux once and finish its first-run setup.
3. Grant this app the Android permission `com.termux.permission.RUN_COMMAND`.
4. In Termux, set `allow-external-apps = true` in `~/.termux/termux.properties`.
5. Use the launcher's installer action to run the official NetHunter Rootless installer, then install any additional Kali tools you want to use.

Termux must support the `RUN_COMMAND` API. Returning command output requires Termux 0.109 or newer. Some actions can prompt for input in the Termux terminal, for example first-time NetHunter installation or KeX password setup. The launcher reports missing Termux permissions or configuration rather than silently failing.

Official setup references:

- [Kali NetHunter Rootless](https://www.kali.org/docs/nethunter/nethunter-rootless/)
- [Termux RUN_COMMAND intent](https://github.com/termux/termux-app/wiki/RUN_COMMAND-Intent)

## Build

Requirements: JDK 17 and an Android SDK installation with Platform 36 and Build Tools 37.0.0.

```sh
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. To install it on a connected device or emulator, select it in Android's package installer or run `./gradlew installDebug`.

### Toolchain used for the checked build

- Eclipse Temurin JDK 17.0.21.1
- Gradle 9.3.1 (included wrapper)
- Android Gradle Plugin 9.1.1
- AGP built-in Kotlin, Kotlin Gradle Plugin 2.2.10
- Android SDK Platform 36
- Android Build Tools 37.0.0
- `minSdk`: 26
- `compileSdk` and `targetSdk`: 36

The starter project declared SDK 37, but the SDK 37 platform install did not complete in the build environment. This build targets API 36 instead. The starter's actual Android Gradle Plugin version was 9.1.1, not 8.9.2. AGP 9 enables built-in Kotlin, so the redundant `org.jetbrains.kotlin.android` plugin and old `kotlinOptions` block were removed; Kotlin targets Java 17 through `compileOptions.targetCompatibility`. Build Tools 37.0.0 is selected explicitly because the environment's automatic installation of Build Tools 36.0.0 was incomplete.

Debug builds use Gradle's standard debug signing configuration. No release keystore is included or used.

## Limits

- This is a home-screen launcher and Termux command bridge, not a replacement Android operating system.
- Kali's root filesystem and packages are not included. NetHunter Rootless, KeX, and individual tools need to be installed in Termux.
- Root-only features and hardware features that require a NetHunter kernel are not provided.
- The launcher has not been verified on a physical device or emulator as part of this build.
