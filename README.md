# MR-Drive (Kotlin / Jetpack Compose)

Build: open the folder containing settings.gradle.kts in Android Studio, let Gradle sync, Build > Build APK(s).
Or push to GitHub and run the "Build MR-Drive APK" workflow.

UI: animated bottom bar / side rail (Home, Guide, Logs, Settings), phone-type cards, sliding segmented
controls, connection stepper, animated radar, error banner that explains Android Auto error 7.

Android Auto layer (protocol/AapEngine.kt): implemented but REFUSED by phones that require a
Google-certified head unit (error 7). Native CarPlay needs Apple MFi hardware.
