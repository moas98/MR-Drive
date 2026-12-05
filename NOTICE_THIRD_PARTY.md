# Third-party notice

## Android Auto reference certificate (app/src/main/res/raw/cert, privkey)

These two files are **Google's own published Android Auto reference head-unit
certificate and private key** (certificate subject "Google-Android-Reference",
issued by "Google Automotive Link", valid 2014–2044). They are not a secret
extracted from any commercial product. This exact key pair has been used openly
by the Android Auto head-unit community for about a decade, originating with
Michael A. Reid's "headunit" project and carried forward by many forks.

MR-Drive obtained this specific copy of the two files from:

- Project: **DiAuto** — https://github.com/shihabal3amri/DiAuto
- Upstream origin noted in that project: Michael A. Reid's "headunit"
  (Copyright 2011–2015 Michael A. Reid), see `COPYRIGHT_MICHAEL_REID_GPLv3AFFERO.txt`
  in that repository.
- DiAuto is licensed under the **GNU Affero General Public License v3 (AGPL-3.0)**.

### What this means for MR-Drive

Because these files were taken from an AGPL-3.0 project, **the Android Auto TLS
component of MR-Drive that uses them (`protocol/AapTls.kt`, `protocol/AapEngine.kt`,
and the `res/raw/cert` / `res/raw/privkey` resources) should be treated as
AGPL-3.0-licensed**, including:

- Keeping this notice and the upstream copyright notices with any copy you
  distribute.
- If you distribute MR-Drive (an APK, a repo, a build) to anyone outside your
  own personal use, you must also make MR-Drive's complete corresponding source
  code available to those recipients under AGPL-3.0.
- If you run MR-Drive as a network service that others interact with, the AGPL's
  network-use clause requires offering them the source too.

This notice does not apply to the rest of MR-Drive (the UI, the USB/Bluetooth/
Wi-Fi layers, the protocol framing written from public protocol documentation),
which you are free to license as you did before. If you want the whole project
under one licence for simplicity, licensing all of MR-Drive as AGPL-3.0 is the
safest way to stay compliant.

### What this certificate does and does not fix

Using Google's own reference credential is why DiAuto and similar projects get
past Android Auto's "communication error 7" (the phone otherwise refuses a
self-signed, unrecognised certificate at the TLS step). It does **not** mean
MR-Drive is now Google-certified, and it does not touch Apple CarPlay at all —
CarPlay still requires Apple's MFi authentication hardware, which this notice
has nothing to do with.
