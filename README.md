# TojiTune
TojiTune - free music app with premium UI styles

## Android fork

TojiTune is a modified GPL-3.0 build of OpenTune (also branded NepTune) by justshivv, aerluc and contributors, based on commit `4581f26a3384bae86831881eda6f8548d63d0dc9`. Changes made 2026-12-31 include the Android identity, icons, community links, update source, support flow, premium controls and optional payment service. See [LICENSE](LICENSE) and [third-party notices](THIRD_PARTY_NOTICES.md).

[Releases](https://github.com/Madarauchiha77131/TojiTune/releases) · [Telegram](https://t.me/+2Fxg6o4jEKAxOGQ1)

Music remains free. The optional ₹50 lifetime purchase changes the main portrait player's transport controls and unlocks three icons in Settings. The original player is the default. UPI donations are separate. The server only handles premium purchases.

## Build and release

Use JDK 21, Android platform 37, build tools 36.0.0 and 35.0.0, NDK 27.2.12479018 and CMake 3.22.1. Run `./gradlew -I gradle/android37.gradle :app:assembleDebug -PuniversalOnly=true` for a development APK. Debug builds omit the optional Telegram music-source library unless built separately. The channel invite opens independently.

For distribution, configure the GitHub Actions secrets `OPENTUNE_KEYSTORE_BASE64`, `OPENTUNE_KEYSTORE_PASSWORD`, `OPENTUNE_KEY_ALIAS` and `OPENTUNE_KEY_PASSWORD` with a dedicated TojiTune release keystore. Keep a secure backup for all future updates. Set repository variable `TOJI_CERT_SHA256` to its lowercase 64-character certificate fingerprint without colons. Optionally set `TOJI_UPI` to override the donation address and `TOJI_SERVER` to the verified HTTPS service origin. Never put mailbox credentials or private signing keys in the repository.

Dispatch the **Release** workflow on main. It builds TDLib, signs phone APKs, checks the certificate and version, and publishes APKs and SHA256SUMS.txt alongside GitHub's corresponding source archive. Bump versionCode and versionName together for subsequent releases. Unrelated upstream workflows are retained with a .disabled suffix. Web pairing and GitHub Pages links require a separate Pages deployment.

## Premium server

See [payment setup](payments/README.md). Without a configured server the app does not initiate premium payments. A configured UPI donation is independent of premium access.

## Upstream notices

## <picture><source media="(prefers-color-scheme: dark)" srcset="docs/icons/gavel-dark.svg"><img src="docs/icons/gavel-light.svg" width="38" height="38" align="absmiddle" alt=""></picture> Disclaimer & Legal Notice

NepTune is built by an independent community of contributors. It is not a Google or YouTube product, and it is not endorsed by or affiliated with Google LLC, YouTube or YouTube Music.

- **Everything streams from its source.** NepTune keeps no music library of its own — nothing is hosted or stored by the project. Tracks play directly from their original sources, or from files you keep on your own device.
- **Your account, your responsibility.** Using third-party services through NepTune must follow those services' terms and the copyright law where you live.
- **Features can change.** Third-party platforms change over time, and no feature that depends on one is guaranteed to work forever.
- **Free as in freedom.** NepTune is GPLv3 software: anyone may study, modify and share it, as long as shared copies stay under the same license and come with their source.

## <picture><source media="(prefers-color-scheme: dark)" srcset="docs/icons/license-dark.svg"><img src="docs/icons/license-light.svg" width="38" height="38" align="absmiddle" alt=""></picture> License

NepTune is licensed under the **GNU General Public License v3.0 (GPLv3)**. See the [LICENSE](LICENSE) file for details.

<p align="center">
  <img src="docs/wave-loop.webp" alt="" width="100%">
</p>
