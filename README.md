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

## What it does

- **Your card.** Name, phone, email, LinkedIn and Instagram. Choose a gradient, hologram,
  stained glass, nacre, brushed metal or flat background, with editable colours and optional four
  corners. Set the name and contact lettering independently: six finishes, four sizes and custom
  colours. Legacy cards retain their automatic text contrast.
- **Preview.** See background and lettering edits live, enlarge the card, and use motion sensors
  or manual tilt controls. The card keeps its physical proportions in portrait and landscape.
- **Share.** The phone emulates an NFC Forum Type 4 Tag carrying a vCard 3.0 record. **Send**
  advertises the card, **Receive** listens.
- **Receive.** Nothing is stored until you accept it. Cards that arrive while the sheet is open wait
  in a queue instead of overwriting each other, and a card you already have is updated rather than
  duplicated.
- **Keep.** Browse received cards in Cover Flow, category shelves or a list. Create private
  categories with names, icons and colours; order cards, mark favourites and filter across every
  view. Notes, dates, call/email actions and *Add to contacts* remain available.
- **View.** Category colours carry into the dark reflective floor. The enlarged card keeps equal
  space above and below its face, with controls beside it in landscape. The home card stays on
  the plain screen background.
- **Undo.** Emptying the library and restoring it keeps each contact's identity, notes, style and
  private organisation, including cards received while Undo is pending.
- **Nothing leaves the phone.** No ads, no analytics, no crash reporting. Links to a profile open in
  the browser: the app never fetches them.

This branch includes backgrounds, lettering and private library organisation. Mosaic and
elemental-effect identifiers are recognised and preserved for compatibility, but those layers
cannot yet be created or rendered. A card using them shows its legacy colours with an explicit
notice. QR sharing and separate Work/Leisure cards arrive in later features. The app currently
has one personal card and shares over NFC.

Updated screenshots for this staged branch have not been captured. Existing store images and
combined-feature captures are historical material, not evidence for this interface.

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
- Custom lettering colours need a legibility check against the selected background; they do not
  inherit the legacy palette's automatic contrast guarantee.

## How it was built

Txoka was built with an AI coding agent (DeepSeek V4.1 Flash 1017,
`deepseek/deepseek-v4.1-flash-1017` on OpenRouter) following the rules in `AGENTS.md`: one branch
per change, no self-merged pull requests, and build, tests, detekt and ktlint before every commit.
The first working version took 43 pull requests; fixing what the phone tests found brought it to
51.

The emulator has no NFC, so the card exchange was debugged by hand on two phones. The results are
in [`NFC_DEVICE_TEST_PLAN.md`](NFC_DEVICE_TEST_PLAN.md).

## Licence

Txoka is free software under the GNU General Public License v3.0 only (`GPL-3.0-only`). See
[`LICENSE`](LICENSE) for the full text. Third-party components and their licences are listed in
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md); the bundled Manrope font uses the SIL Open
Font License 1.1 (`licenses/Manrope-OFL.txt`). The licence texts also ship inside the APK under
`assets/`.

Release history: [`CHANGELOG.md`](CHANGELOG.md).
