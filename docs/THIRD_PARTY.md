# Third-party notices

MRAuto is maintained by Mohammed Saigh and published at
https://github.com/moas98/MR-Drive under AGPL-3.0. Required copyright notices
ship with the source: see [LICENSE](../LICENSE) and
[COPYRIGHT_MICHAEL_REID_GPLv3AFFERO.txt](../COPYRIGHT_MICHAEL_REID_GPLv3AFFERO.txt).

- FFmpeg 7.1.1: the bundled ARM64 software HEVC libraries report LGPL-2.1-or-later.
  Headers, notices and configuration guidance are in `app/src/main/cpp/ffmpeg/`.
  Upstream source: https://ffmpeg.org/releases/ffmpeg-7.1.1.tar.xz
- libusb: dynamically linked USB support, LGPL-2.1-or-later.
  Source and license: https://github.com/libusb/libusb
- Material Symbols (Apache-2.0): the dashboard turn card's maneuver glyphs
  (`app/src/main/res/drawable/ic_turn_card_*.xml`).
  Source: https://github.com/google/material-design-icons
- Kotlin, AndroidX, Material Components, protobuf and other dependencies are declared
  in the Gradle build files. Their original notices and licenses apply.
- Android Auto name and mark belong to Google. BYD belongs to its respective owner.
  Neither company endorses this independent project.

## BYD HUD maneuver icons

Required Notice: Copyright AndyShaman (https://github.com/AndyShaman/BYDMate)

The maneuver PNGs under `app/src/main/assets/byd-hud-icons` were imported with
PolyForm Noncommercial 1.0.0 terms. The required notice is included alongside the
assets. These files are separate from the project code license. The validated
DiLink5.1 windshield path uses factory turn codes rather than these images.
