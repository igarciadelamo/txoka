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

Share a contact card by holding two NFC phones together or showing its QR code. The other person
decides whether to keep it; over NFC, they can send theirs back on a second tap. Sharing is direct:
there is no backend, no account and no `INTERNET` permission.

## What it does

- **Leisure and Work cards.** Keep two independent personal cards, each with its own contact
  details and design. Select which one to share. Your existing card becomes Leisure on upgrade;
  editing or deleting one card preserves the other.
- **A design built in layers.** Combine a background, mosaic, effect and lettering. Choose a
  two-colour or four-corner gradient, hologram, stained glass, nacre, brushed metal or flat colour;
  add one of 29 local mosaics; then select water, earth, wind/mist, fire or **No effect**.
- **Independent lettering.** Give the name and contact details their own colour, size and finish.
  Four size presets and six finishes include plain, embossed, raised, framed, metallic and bubble
  lettering. Metallic shine follows the letters themselves. Text and spacing scale with the card.
- **Visual editing and movement.** Compact previews show the selected background, mosaic and
  lettering. Choose where a colour applies on a miniature card, use 36 instant presets or confirm
  a custom HSV/HEX colour. Light and dark themes follow the system. Lighting responds to both
  tilt axes, with a manual joystick, centering and pause controls. The landscape viewer fits the
  complete card with balanced margins and a reflection below it, with controls beside it. The main
  screen shows your personal card directly, without a reflective floor.
- **Direct NFC and QR sharing.** **Send** offers the selected personal card and **Receive** listens.
  Double-tap your card, or use **Show QR**, to turn it over without shifting its layout. Its QR
  carries the contact details and supported design. Received cards have no QR display or export
  action.
- **QR images and personal backups.** Scan with the optional camera or open a QR image through
  Android's file picker. Save your personal card as a QR PNG to a location you choose. To restore
  it, select Leisure or Work, open the image and confirm the preview; the other personal card
  stays intact. Camera access is requested only after **Use camera**. Image import and export
  need no camera or storage permission.
- **Receive with confirmation.** Nothing is stored until you accept it. Cards that arrive while
  the sheet is open wait in a queue. Recognised contacts are updated instead of duplicated,
  preserving your private notes. Open a received card full screen, call or email its author, or
  use **Add to contacts** without granting `WRITE_CONTACTS`.
- **A visual library.** Browse with a swipeable Cover Flow, category shelves or a searchable list.
  The active card sits above its reflection, while its category colours blend into a black floor
  and change as you swipe. Filter all three views by category, including uncategorised cards,
  alongside search, favourites and recent cards.
- **Your organisation.** Give categories custom names, icons and flat or two-colour backgrounds.
  Reorder categories and cards, move cards between them and mark favourites. Categories, order,
  notes and favourites stay on your device and never travel with the shared card.
- **Offline by design.** No backend, account, ads, analytics, crash reporting or `INTERNET`
  permission. Artwork and animation are bundled with the app; NFC and QR carry compact design
  settings. Older readers retain the contact and its fallback colours. External profile links
  open in the browser rather than being fetched by Txoka.

## Requirements

Android 8.0 (API 26) or newer. NFC exchange needs two phones with NFC. QR provides another way to
share: display the code for another phone to scan, or import a QR image in Txoka. NFC and camera
hardware are optional; the card editor, library and image import work without them.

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

The native implementation and compact wire format are documented in
[`CARD_APPEARANCE.md`](CARD_APPEARANCE.md).

## Screenshots and review

**Current screenshots are pending capture for app revision `5865565`.** The previous images do
not show the current reflective floor, Leisure/Work selection, personal QR backup or fixed
landscape layouts. They are retained as historical evidence rather than displayed as the current
interface:

- [Library and landscape gallery](store/screenshots/library/README.md): 22 native Android captures
  from app revision `d9c1c01`, including the older received-card QR flow.
- [Materials and QR gallery](store/screenshots/materials-qr/README.md): the preceding material and
  personal QR baseline.
- [Editor gallery](store/screenshots/review/README.md): the earlier card editor.

All gallery contacts are fictional. Source revisions, validation results and pending device
checks are recorded in [`TESTING.md`](TESTING.md). The latest changes have passed JVM and static
checks; their new instrumented cases are compiled but still await device execution.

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
- No sync or vCard-file/library export: notes are plain text, one per contact, and stay private.
- The NFC message is limited to 768 bytes, including its record framing and Android Application
  Record. A larger card can be saved for QR sharing if its UTF-8 vCard fits the separate 2,048-byte
  QR limit; the editor warns that NFC is unavailable for that card.
- QR export is available only for personal cards, but anyone with an exported QR image can copy
  or read it; the image carries no proof of authorship.
- Large QR codes need enough screen space and a clear view. Physical camera interoperability
  still needs device checks; other scanners may ignore Txoka's appearance extension.
- Appearance and NFC interoperability need validation on physical phones. A sensorless device can
  display designs and use manual movement controls. User-selected text colours may need adjustment
  for contrast.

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
