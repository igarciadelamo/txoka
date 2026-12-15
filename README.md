<p align="center">
  <img src="store/txoka_icon_app-playstore.png" width="104" alt="">
</p>

<h1 align="center">Txoka</h1>

<p align="center">Your contact card, phone to phone. No account, no internet permission.</p>

<p align="center">
  <img alt="Android 8.0 or newer" src="https://img.shields.io/badge/Android-8.0%2B-3ddc84?logo=android&logoColor=white">
  <a href="LICENSE"><img alt="Licence: GPL-3.0-only" src="https://img.shields.io/badge/licence-GPL--3.0--only-blue"></a>
  <img alt="Internet permission not requested" src="https://img.shields.io/badge/INTERNET-not%20requested-critical">
  <img alt="Kotlin and Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white">
</p>

Share a contact card by holding two phones together. The other phone sees the card, decides whether
to keep it, and can send theirs back on a second tap. Everything stays on the two phones: there is
no backend, no account and no `INTERNET` permission.

<p align="center">
  <img src="store/screenshots/readme/01-hub.png" width="24%" alt="Personal card with a stained-glass background">
  <img src="store/screenshots/readme/04-editor.png" width="24%" alt="Background editor with colour handles on a miniature card">
  <img src="store/screenshots/readme/05-lettering.png" width="24%" alt="Six lettering finishes with separate name and contact controls">
  <img src="store/screenshots/readme/06-nacre.png" width="24%" alt="Four corner colours on a nacre card in dark mode">
</p>

## What it does

- **Your card.** Name, phone, email, LinkedIn and Instagram. Choose a gradient, hologram,
  stained glass, nacre, brushed metal or flat background, with editable colours and optional four
  corners. Set the name and contact lettering independently: six finishes, four sizes and custom
  colours. Legacy cards retain their automatic text contrast.
- **Preview.** See background and lettering edits live, enlarge the card, and use motion sensors
  or manual tilt controls. The card keeps its physical proportions in portrait and landscape.
- **App theme.** In *Settings → App theme*, choose *System* (default), *Light* or *Dark*.
  Txoka remembers your choice on this phone. Card colours stay as the author chose them.
- **Share.** The phone emulates an NFC Forum Type 4 Tag carrying a vCard 3.0 record. **Send**
  advertises the card, **Receive** listens.
- **Receive.** Nothing is stored until you accept it. Cards that arrive while the sheet is open wait
  in a queue instead of overwriting each other, and a card you already have is updated rather than
  duplicated.
- **Keep.** A searchable library with the date, a note you can add, call and email actions, and
  *Add to contacts* without asking for `WRITE_CONTACTS`.
- **Nothing leaves the phone.** No ads, no analytics, no crash reporting. Links to a profile open in
  the browser: the app never fetches them.

Cards saved in an earlier preview keep their background and lettering. You can edit either
without recreating the card. Other saved style details stay intact when you save or share it.

<details>
<summary>More Android screenshots · receiving, library, dark mode and landscape</summary>

<p align="center">
  <img src="store/screenshots/readme/02-incoming.png" width="30%" alt="A simulated incoming card with Save contact and Discard actions">
  <img src="store/screenshots/readme/03-library.png" width="30%" alt="The searchable list of received cards">
  <img src="store/screenshots/readme/07-hub-dark.png" width="30%" alt="The saved nacre card on the home screen in dark mode">
</p>
<p align="center">
  <img src="store/screenshots/readme/08-viewer.png" width="92%" alt="The complete nacre card in landscape with tilt controls to the right">
</p>

Captured on an Android 15 emulator with fictional contacts. The emulator has no NFC hardware,
so the home screen shows “NFC unavailable” and the incoming card was simulated.

</details>

## Requirements

Two Android phones with NFC, on Android 8.0 (API 26) or newer. One phone is enough to create a card
and keep the ones you receive; exchanging needs two.

## Build and run

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"

./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest detekt ktlintCheck
./gradlew :app:installDebug
```

Release signing, coverage, instrumented tests and the NFC device plan are in
[`TESTING.md`](TESTING.md). How the app is put together, what travels over the tag and why it looks
the way it does are in [`ARCHITECTURE.md`](ARCHITECTURE.md).
The immutable appearance bytes and compatibility rules are in [`CARD_APPEARANCE.md`](CARD_APPEARANCE.md).

## Known limitations

- The hub role decides the NFC mode, so one tap carries one card and the phone that listens cannot
  also advertise. Which phone ends up as the card is still up to the controllers.
- HCE answers only while the screen is on, and a locked phone with *Require device unlock* on
  answers `6985` instead.
- The NDEF AID `D2760000850101` is shared with every NDEF HCE app, so another app can claim the tag.
- Reading an emulated card needs an app that handles `NDEF_DISCOVERED` for `text/vcard`; without
  Txoka installed the phone will not offer to save the contact on its own.
- Phone numbers typed without a prefix use the country picked in the editor, which defaults to the
  SIM region, then the network, then the device locale and finally Spain.
- No sync and no export: notes are plain text, one per contact.
- Sharing as a vCard file or a QR code is not implemented; the card travels over NFC only.
- Save is blocked when the complete NDEF message, including appearance and the Android Application
  Record, exceeds 768 bytes. Fields and style are never silently truncated to make them fit.
- Lettering the user has not coloured is automatic: the finish keeps its own tone while it stays
  visible (2:1) on the painted surface, and switches to white or near-black when it does not. A
  colour the user picks is painted as chosen and needs its own legibility check.
- NFC Kit can inject the intent and reader-mode receive paths on an emulator (API 26, 30, 34, 35,
  36 and 37), but not HCE or phone-to-phone exchange.

## How it was built

Txoka was built with an AI coding agent (DeepSeek V4.1 Flash 1017,
`deepseek/deepseek-v4.1-flash-1017` on OpenRouter) following the rules in `AGENTS.md`: one branch
per change, no self-merged pull requests, and build, tests, detekt and ktlint before every commit.
The first working version took 43 pull requests; fixing what the phone tests found brought it to
51.

The emulator has no NFC radio, so the card exchange was debugged by hand on two phones; the results
are in [`NFC_DEVICE_TEST_PLAN.md`](NFC_DEVICE_TEST_PLAN.md). Debug builds can inject a fake tag with
[NFC Kit](https://github.com/igarciadelamo/nfc-kit) to exercise the intent, cold-start and
reader-mode receive paths without hardware; see
[`TESTING.md`](TESTING.md#nfc-without-hardware-debug-builds-only).

## Licence

Txoka is free software under the GNU General Public License v3.0 only (`GPL-3.0-only`). See
[`LICENSE`](LICENSE) for the full text. Third-party components and their licences are listed in
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md); the bundled Manrope font uses the SIL Open
Font License 1.1 (`licenses/Manrope-OFL.txt`). The licence texts also ship inside the APK under
`assets/`.

Release history: [`CHANGELOG.md`](CHANGELOG.md).
