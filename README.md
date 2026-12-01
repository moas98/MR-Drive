[![Android](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?style=flat&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=flat&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Min SDK](https://img.shields.io/badge/Min_SDK-28-blue.svg)](https://android-arsenal.com/api?level=28)
[![Target SDK](https://img.shields.io/badge/Target_SDK-35-orange.svg)](https://android-arsenal.com/api?level=35)

**MR-Drive** is a modern Android application built with Kotlin, Jetpack Compose, and Material 3.

## Tech Stack and Architecture

- **UI:** Jetpack Compose with Material 3.
- **Concurrency:** Kotlin Coroutines and Flow.
- **Lifecycle:** AndroidX Lifecycle Runtime KTX.
- **Build system:** Gradle 8.9 and Android Gradle Plugin 8.6.1.
- **Release optimization:** R8 code shrinking and resource shrinking.

## Prerequisites

- Android Studio (Ladybug / Koala or newer recommended)
- JDK 17
- Android SDK (Compile SDK 35, minimum SDK 28)

## Building and Running

### Debug build

Build a debug APK for development and testing:

```powershell
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`.

### Release build

```powershell
./gradlew assembleRelease
```

Release APKs are written to `app/build/outputs/apk/release/`.

### Release signing

Release signing is configured with environment variables so signing credentials can stay outside version control:

- `MR_KEYSTORE`: path to the `.jks` or `.keystore` file
- `MR_STORE_PASS`: keystore password
- `MR_KEY_ALIAS`: key alias
- `MR_KEY_PASS`: key password

The `.gitignore` excludes local keystores, Android Studio and Gradle state, build outputs, and the machine-specific `local.properties` file. The Gradle wrapper files and project sources remain versionable.

## Project Structure

```text
MR-Drive/
├── app/
│   ├── src/main/
│   │   ├── java/com/mr/drive/  # Kotlin source files
│   │   ├── res/                # Resources, drawables, USB device filters
│   │   └── AndroidManifest.xml
│   ├── build.gradle.kts        # App build configuration
│   └── proguard-rules.pro      # R8 / ProGuard rules
├── gradle/                     # Gradle wrapper configuration
├── build.gradle.kts            # Project build configuration
├── settings.gradle.kts         # Gradle settings and repositories
└── gradle.properties           # JVM and Gradle properties
```

## License

This project is proprietary and confidential.
