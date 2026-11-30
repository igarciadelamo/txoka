# Changelog

All notable changes to Txoka are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/spec/v2.0.0.html). The version here matches `versionName` in
`app/build.gradle.kts`; `versionCode` follows the Play upload order.

## [Unreleased]

### Added

- Layered card appearance: gradient, holographic, stained-glass, nacre, brushed-metal or flat
  backgrounds, bundled vector mosaics, elemental effects and independent name/contact lettering,
  sizes and colours. The three materials use bundled RGB textures directly edited from the
  approved reference, local palette remapping and anchored two-axis lighting within the existing
  style format.
- Compact versioned NFC style extension with palette fallback for older readers and strict
  malformed-extension handling within the existing 768-byte message limit.
- Local appearance persistence, Room schema 3 migration, motion controls and a landscape-aware
  full-screen card viewer.
- Appearance contract and browser design reference.
- Separate Leisure and Work cards with independent contact details and artwork. Existing personal
  cards start in Leisure. Save the selected card as a QR PNG or restore it from an image.
- Double-tap your personal card or use **Show QR** to flip it in place. Received cards open
  on their front and have no QR sharing or export action.
- QR scanning with CameraX and bundled ZXing, plus image import through the system file picker.
  Optional camera permission is requested only after **Use camera**; image import needs no camera
  or storage permission. Contacts still require confirmation and private notes are not shared.
- QR-only profiles up to 2,048 UTF-8 vCard bytes. Profiles above the unchanged 768-byte NFC message
  cap can be saved with a warning; HCE clears the previous card instead of serving stale data.
- Received-card Cover Flow with a frontal active card, angled static neighbours, swipe snapping,
  previous/next actions and a category-colour backdrop that fades into a reflective black floor.
- Category shelves and searchable list alternatives, favourites, and private category names,
  icons, flat/gradient colours, category/card ordering and moves. Filter any view by category.
  Organisation uses a separate local DataStore; Room and the NFC/QR formats are unchanged.
- An immersive landscape viewer that fits the physical card ratio to the available height and
  keeps movement, QR and close controls beside the card.

## [1.1.0] - 2026-11-30

`versionCode` 2. The Room schema stays at version 2, so updating keeps the card, the library and the
notes.

### Added

- **Receive without a card.** A phone with no card listens instead of offering to send, says it is
  ready to receive and still offers to create the card. Creating one switches the hub back to Send.
- **Receive a card** in the empty library, which returns to the hub in Receive mode.
- **Undo** deleting a single received contact from the snackbar.

### Changed

- Library search ignores accents and matches phone numbers by digits, so `jose` finds `José` and
  `600112233` finds `+34 600 11 22 33`.
- The received-card note saves when leaving the screen; the save button is gone.
- Social links on a received card say they open outside the app.
- Settings hides the sharing group when there is no card.

### Fixed

- Card initials stay readable on every palette, including dark cards.
- Incoming vCards are sanitised before they are queued.
- The hub keeps listening without a card: a received card no longer opens a return offer that has
  nothing to send and stops reading for a minute.
- The hub keeps the screen on while NFC is enabled, with or without a card.

## [1.0.0] - 2026-11-12

First public release. `versionCode` 1, minimum Android 8.0 (API 26), Room schema version 2.

### Added

- **Card editor.** Name, phone with a country picker for national numbers, email, LinkedIn and
  Instagram. The name and at least one of the four details are required, and every field that is
  present is shared. Per-field limits keep a card inside the NDEF budget, and the encoded size is
  checked before saving.
- **Card design.** Seven two-colour gradients in a 4×2 grid plus a custom colour picked on a hue
  wheel, with a live preview and a text colour chosen by WCAG contrast.
- **Sharing over NFC.** The phone emulates an NFC Forum Type 4 Tag that carries the card as a vCard
  3.0 NDEF record, under the NDEF Forum AID and a Txoka AID. Reading uses foreground dispatch, so
  one phone can send and receive at the same time even with other NDEF apps installed.
- **Send and Receive roles.** A two-state control instead of a switch, because "stop sending" means
  "start receiving". The role lasts for the session and resets to Send.
- **Return offer.** After a card arrives while receiving, the phone offers its own for 60 seconds,
  with a live countdown and a Cancel action. The window runs on the real clock, so it keeps counting
  while the app is in the background.
- **Incoming card sheet.** Shows the sender, the card, "Shared over NFC" and reasons to save or
  discard. Cards queue up in arrival order with "1 more card is waiting" and an identical card
  already queued is ignored.
- **Repeated cards update instead of duplicating.** A normalised phone, email or social handle
  matches an existing contact: saving refreshes the sender's fields and the date, keeps the local
  note and says "You already have …" before accepting. Ambiguous matches are stored as new cards.
- **Received library.** List with search, detail with date and note, call and email actions,
  *Add to contacts* prefilled in the system editor, delete one card, and *Empty library* with a
  confirmation dialog and an undo snackbar.
- **Settings.** Require device unlock before sharing, an NFC-off warning that opens the system
  settings, the received library and About. Debug builds add two rows that simulate incoming cards
  through the real NDEF and vCard round trip.
- **About.** Version, a privacy summary covering local storage and the Android system backup, the
  author section, the GPL-3.0-only summary and the Manrope attribution.
- **Interface.** English and Spanish with a test that enforces parity and placeholder parity, the
  bundled Manrope font, light and dark themes that follow the system, a single system splash, and
  predictive back. Content is capped at 560 dp in landscape and wide windows.
- **Accessibility.** 48 dp touch targets, content descriptions on icon-only buttons, merged
  semantics on cards and rows, and card contrast checked by tests.

### Notes

- Sharing and receiving need NFC hardware; without it the app still creates, edits and keeps cards
  and explains the limitation.
- There is no `INTERNET` permission and no analytics, advertising, crash reporting or tracking. See
  the [privacy policy](https://igarciadelamo.github.io/txoka/privacy/).
- With Android backup enabled, the system may copy the card and the library to the user's own
  Google account. That copy belongs to the user's account, not to Txoka.
- Phone numbers typed without a country prefix use the country picked in the editor, which defaults
  to the SIM region, then the network, then the device locale and finally Spain.
- Open-source licence: GPL-3.0-only, with third-party notices in `THIRD_PARTY_NOTICES.md`.

[1.0.0]: https://github.com/igarciadelamo/txoka/releases/tag/v1.0.0
[1.1.0]: https://github.com/igarciadelamo/txoka/releases/tag/v1.1.0
