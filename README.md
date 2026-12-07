# MR-Drive 🚗📱

MR-Drive is a modern Android Auto projection client built with **Kotlin** and **Jetpack Compose**, featuring an intuitive UI, robust USB/Wi-Fi connectivity, and full protocol support for Android Auto head-unit communication.

---

## 📥 Direct APK Download

You can download the signed release APK directly and install it on your Android device:

👉 **[Download MR-Drive v1.0.0 APK (MR-Drive-release.apk)](MR-Drive-release.apk)**

---

## Features & Architecture

- **Jetpack Compose UI**: Animated bottom bar / side rail (Home, Guide, Logs, Settings), phone-type cards, sliding segmented controls, connection stepper, animated radar, and error handling for Android Auto error 7.
- **Android Auto Protocol Layer** ([AapEngine.kt](app/src/main/java/com/mr/drive/protocol/AapEngine.kt)): Version exchange, TLS handshake, service discovery, channel setup, H.264 video decoding, PCM audio playback, sensors, and touch input forwarding.
- **TLS Handshake** ([AapTls.kt](app/src/main/java/com/mr/drive/protocol/AapTls.kt)): Client-side TLS using Android Auto reference certificates (`res/raw/cert` and `res/raw/privkey`) preventing "communication error 7".
- **USB Bulk Transport** ([UsbBulkTransport.kt](app/src/main/java/com/mr/drive/connectivity/usb/UsbBulkTransport.kt)): Retries transient read/write glitches and clears stalled endpoints instead of treating hiccups as fatal disconnects.

---

## Building from Source

1. Clone the repository and open the folder in **Android Studio**.
2. Let Gradle sync dependencies.
3. Build the APK via **Build > Build Bundle(s) / APK(s) > Build APK(s)** or run:
   ```bash
   ./gradlew assembleRelease
   ```
4. The signed release APK will be generated at `app/build/outputs/apk/release/MR-Drive-release.apk`.

---

## License & Third-Party Notice

Read [NOTICE_THIRD_PARTY.md](NOTICE_THIRD_PARTY.md) before distributing MR-Drive.
