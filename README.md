# MR-Drive (Kotlin / Jetpack Compose)

Build: open the folder containing settings.gradle.kts in Android Studio, let Gradle sync, Build > Build APK(s).
Or push to GitHub and run the "Build MR-Drive APK" workflow.

UI: animated bottom bar / side rail (Home, Guide, Logs, Settings), phone-type cards, sliding segmented
controls, connection stepper, animated radar, error banner that explains Android Auto error 7.

## Android Auto layer
protocol/AapEngine.kt - version exchange, TLS handshake, service discovery, channel setup,
                        H.264 video, PCM audio, sensors, touch input.
protocol/AapTls.kt    - TLS client (the head unit is the TLS client). It now loads the Android
                        Auto reference certificate from res/raw/cert and res/raw/privkey instead
                        of generating one at runtime, because a self-generated certificate is
                        refused by the phone with "communication error 7".

Read NOTICE_THIRD_PARTY.md before you distribute MR-Drive. That certificate/key pair came
from the AGPL-3.0-licensed DiAuto project, which makes this TLS component AGPL-3.0 too: keep the
notices, and if you hand MR-Drive to anyone else, make the source available to them.

This is a known community reference credential used by several open-source Android Auto head
units, not an official Google certification. Native Apple CarPlay still needs Apple's MFi
authentication hardware, which none of this touches.

## USB
connectivity/usb/UsbBulkTransport.kt retries transient read/write glitches and clears a stalled
endpoint before giving up, instead of treating any hiccup as a fatal disconnect.

## Not included
Native iPhone CarPlay, microphone / voice assistant, GPS forwarding, multi-touch.
