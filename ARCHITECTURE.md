# Architecture

How the app is put together, what travels over the tag and why the design looks like this. The
summary is in the [`README`](README.md) and the checks are in [`TESTING.md`](TESTING.md).

## Features in detail

### Your card

- Name plus at least one of the four details: a phone number, an email address, a LinkedIn handle or
  an Instagram handle.
- Optional LinkedIn and Instagram handles, shared as bare usernames. The card shows both in one row
  with only the username, never the full link; tapping a link in the received detail opens the
  browser or the installed app. When a card has no phone or email the handles take the main slot,
  full width and at title size.
- Every value you fill in is shared. There are no per-field sharing flags.
- Six backgrounds: gradient, hologram, stained glass, nacre, brushed metal and flat. The palette
  controls edit the diagonal colours and optional top-right/bottom-left colours. Flat uses one
  fill and rejects four corners. Name and contact lettering each have six finishes, four size
  presets and an optional RGB colour. Legacy cards retain WCAG-based automatic foregrounds;
  explicit styles use the finish's default or the chosen colour.
- The Background and Data tabs keep a live card preview visible. Data separates contact fields
  from lettering controls. Motion sensors, calibration and manual tilt remain local.
  The expanded viewer and adaptive landscape editor keep the card's ISO ID-1 proportions.
- One personal profile is stored. Every valid V1 style renders its background and lettering.
  The editor preserves other recognised fields when saving or sharing. Only cards without a
  decoded style use the legacy gradient. See [the appearance contract](CARD_APPEARANCE.md).
- The editor validates the phone number and the email, keeps the preview in sync and saves the
  whole card at once. Back discards the draft; the overflow menu deletes the card after a
  confirmation.

### Sharing over NFC

- The phone emulates an NFC Forum Type 4 Tag that carries the card as a vCard 3.0 NDEF record.
- Which phone acts as the card is a controller race, so the hub picks the role: **Send** advertises
  the card with host card emulation, **Receive** only listens through reader mode. The role lives in
  memory and starts on Send at every launch.
- After receiving a card while in Receive, a phone that has a card offers it for 60 seconds so the
  other phone can read it back on a second tap. The offer is one shot, which is what stops two
  phones from bouncing cards forever. A phone without a card keeps listening instead, because it
  has nothing to offer.
- An optional setting requires the device to be unlocked before the card is served.
- When the device has no NFC hardware, the app explains the limitation and hides the sharing
  controls instead of failing silently.

### Receiving

- Tap a Txoka phone, or any NDEF tag that carries a `text/vcard` record, and the card opens for
  confirmation before it is stored.
- Nothing is saved until the card is accepted.
- Cards that arrive while the confirmation is open wait in a queue instead of replacing each other:
  the sheet shows the first one, says how many are behind it, and moves on as you accept or
  discard. An identical card already waiting is ignored, so a repeated tap does not stack it.
- The `NDEF_DISCOVERED` intent filter also handles a tag while Txoka is not in the foreground.
- Debug builds include NFC Kit's `nfc-test`, which injects a fake NFC-A/NDEF tag through the intent
  path, a cold-start trampoline and the reader-mode callback. `nfc-reader` routes reader mode
  through `NfcReaders`, so the same production callback can consume a simulated
  `Ndef.connect()`/read on API 26, 30, 34, 35, 36 and 37. It is debug-only, never in release or
  preview, and it cannot emulate HCE; real radio and vendor behaviour still need hardware.

### Received contacts

- Searchable library grouped into Today and Earlier.
- Detail view with the sender's card, the date, call and email actions, a note and delete.
- LinkedIn and Instagram handles, when present, open the profile in the browser or the installed
  app. No permission is needed: the link leaves the app and Txoka never fetches anything.
- *Add to contacts* opens the system editor prefilled through `ContactsContract.Intents.Insert`,
  so Txoka never asks for `WRITE_CONTACTS`.
- Sharing a card again refreshes the stored contact instead of adding a copy: a normalised phone
  (digits only), a lowercased email or a bare social handle identifies it, the sender's fields win,
  the date moves the contact to the top and the local note is kept. Cards that only share a name are
  kept separately.
- Received cards keep the sender's colours and complete recognised appearance. The received
  library remains a searchable list; category organisation and Cover Flow are later features.

### Privacy and storage

- Local-first: no backend, no account and no `INTERNET` permission. The app itself never uploads
  anything.
- The profile and the sharing preferences live in DataStore; received contacts and their notes live
  in a local Room database.
- Room version 3 adds a nullable `appearance` column. The explicit 2→3 migration preserves
  contacts, IDs, dates and notes; older cards keep a null style. The 1→2 migration remains available.
  The single profile's existing DataStore keys remain compatible and gain the encoded appearance.
- Both stay in the user's own Google backup, so a reinstall or a new phone restores the library.
  That copy belongs to the device's account, not to Txoka.
- The full wording, including the backup caveat, is in `docs/privacy-policy.md`. It is published
  with GitHub Pages at <https://igarciadelamo.github.io/txoka/privacy/>, the public URL that Play
  Console declares, and it is mirrored in the About screen.
- Deleting the card clears only the profile. The app theme, share settings and received contacts stay.

### Settings and About

- The app follows Android by default. Settings can override this with Light or Dark.
  `ThemeRepository` stores the override in the existing preferences DataStore under
  `ui.dark_theme`. Choosing System removes the key. It is independent of the card and NFC payload.
- Sharing switches, the received library and an About screen with the version, a privacy summary
  (local storage plus the Android backup caveat), the author, the licence summary and the Manrope
  attribution.
- In the preview build, Settings offers *Simulate an incoming card* and *Simulate two incoming
  cards*. Both run demo cards through the real NDEF and vCard round trip; the second one queues two
  different senders. Debug builds use the NFC Kit harness instead, and release hides both.

### Languages and accessibility

- English and Spanish in both light and dark themes.
- Layouts are designed for 100 % and 200 % font scale.
- 48 dp touch targets, content descriptions on icon-only buttons, merged semantics on cards and
  list rows, labelled search fields and switch rows that act as a single target.
- Palette swatches expose their preset number and radio-button role, and country rows announce the
  country and dial code instead of the flag emoji.

## Platform

Kotlin and Jetpack Compose with Material 3. The app runs on Android 8.0 (API 26) and newer. NFC is
optional: without NFC hardware the card can still be created and kept, but it cannot be shared or
received.

## Design

The visual system is "editorial": a warm canvas (`#F7F5F2`, dark `#121113`), white surfaces with
20–28 dp radii, one strong colour per screen and the card as the hero. Manrope (SIL Open Font
License, see `licenses/Manrope-OFL.txt`) covers display, titles and body; Android falls back to the
system font for scripts the bundled weights do not include.

Tokens live in `ui/theme`: `Spacing`, `Corners`, `TxokaShapes`, the light and dark schemes and the
extra roles (hairline, accent-soft, success, warning) exposed through `MaterialTheme.txoka`. Shared
pieces are `ContactCard` (hero and preview layouts), `TxokaField`, `Eyebrow`, `TxokaAppBar` and the
shared buttons, so screens do not invent their own paddings.

There is a single splash: the Android one. It shows the brand mark over the brand indigo and, on
Android 12 and newer, the wordmark as a branding image at the bottom. Nothing else is drawn on top,
so no second splash appears.

## Stack

Kotlin, Jetpack Compose with Material 3, Hilt, coroutines and Flow, Room, DataStore and
libphonenumber. Single Gradle module, minSdk 26, target and compile SDK 37. Manrope is bundled as
five static weights, subset to Latin.

```
app/src/main/java/es/igarciadelamo/txoka
├── ui/        Compose screens, view models, navigation, theme
├── domain/    Models, protocol codec, repository contracts
├── data/      DataStore and Room implementations
└── nfc/       HCE service, reader mode and demo transport
```

## Architecture

```
┌───────────────────────────── Compose UI ─────────────────────────────┐
│ ShareScreen · ProfileEditor · Settings · Received list/detail        │
│ ReceiveConfirm (overlay)                                             │
└───────────────▲───────────────────────────────────▲──────────────────┘
                │ StateFlow                          │ events
        ┌───────┴────────┐                  ┌────────┴─────────┐
        │  ViewModels    │                  │  IncomingCards   │
        └───────▲────────┘                  └────────▲─────────┘
                │                                    │
   ┌────────────┴─────────────┐          ┌───────────┴──────────┐
   │ domain repositories      │          │ nfc                  │
   │ ProfileRepository        │          │ NfcReader (tags)     │
   │ ShareSettingsRepository  │          │ HceCardPublisher     │
   │ ReceivedContactRepository│          │ HceResponder/T4T     │
   └────────────▲─────────────┘          └───────────▲──────────┘
                │                                    │
   ┌────────────┴─────────────┐          ┌───────────┴──────────┐
   │ data                     │          │ domain/protocol      │
   │ DataStore profile/settings│         │ VCardSerializer      │
   │ Room received contacts   │          │ NdefMessage          │
   └──────────────────────────┘          │ Type4Tag (APDU)      │
                                         └──────────────────────┘
```

The domain layer has no Android dependencies except through interfaces, so the vCard, NDEF and
Type 4 Tag code runs as plain JVM unit tests.

**Sharing.** `HceCardPublisher` observes the profile and the share settings, builds the payload
and hands the encoded NDEF message to `HceResponder`, which keeps one `Type4Tag` instance per
card. `NdefHceService` forwards each APDU from Android to the responder and resets the selection
state when the reader goes away.

**Receiving.** Two paths feed the same confirmation overlay:

1. While the hub is on screen, `NfcReader` reads the tag itself: reader mode on **Receive** and
   foreground dispatch on **Send**. Both decode the NDEF message and hand the card over.
2. The activity's `NDEF_DISCOVERED` filter covers the case where the system launches Txoka with a
   tag intent while the app is not in the foreground.

Both push a `VCardPayload` into `IncomingCards`, which keeps them in arrival order. The UI collects
the queue, shows the first card and offers the next once it is accepted or discarded.

**Storing.** `RoomReceivedContactRepository` maps entities to domain objects, finds the contact a
card belongs to by its keys and persists the sender's colours and encoded appearance with the contact.

## Protocol

The card is a vCard 3.0 document carried in a single NDEF record with MIME type `text/vcard`,
followed by an Android Application Record for `es.igarciadelamo.txoka`. The AAR is what makes the
receiving phone open Txoka instead of showing an app chooser or letting another NFC app claim the
tag; it adds 40 bytes to the message and readers ignore it. Txoka adds the following properties to
the vCard that other readers simply ignore:

| Property | Meaning |
| --- | --- |
| `X-TXOKA-PROTOCOL` | Payload version, currently `1` |
| `X-TXOKA-CARD-ACCENT` | First gradient colour, `#RRGGBB` |
| `X-TXOKA-CARD-ACCENT2` | Second gradient colour |
| `X-TXOKA-STYLE` | Optional strict V1 appearance extension |

With four corners, the two legacy accents remain top-left and bottom-right so older readers have
a complete diagonal fallback. STYLE carries known identifiers and RGB values, never artwork,
sensor readings or calibration. Its full recognised contract includes mosaic and effect IDs that
this stage does not render. Rendering capabilities never rewrite received or saved styles.

Social handles travel as standard `URL` properties, one per network, so any contact app can open
them:

```
URL;TYPE=LINKEDIN:https://www.linkedin.com/in/isidro-garcia
URL;TYPE=INSTAGRAM:https://www.instagram.com/isidro.png
```

Text values are escaped as vCard requires (`\n`, `\,`, `\;`, `\\`) and long lines are folded at
75 octets. Only `FN`, `TEL`, `EMAIL`, `URL`/`X-SOCIALPROFILE`, `N`, the listed `X-TXOKA-*` properties
and `VERSION` are read; everything else, including photos and addresses, is ignored. A handle can
arrive as `URL` or as `X-SOCIALPROFILE` from another app, and when the type is missing the network
is recognised from the link itself. Invalid colours fall back to the default palette, so a card
written by another app still loads. A malformed STYLE is rejected atomically while valid contact
data and legacy colours survive. The NDEF message is capped at 768 bytes: the editor limits the
name, the phone, the email and the handles, and refuses to save a card whose encoded vCard would
not fit, because HCE publishes nothing above the limit. The cap includes STYLE, record framing and
the AAR. No QR transport or alternate save budget exists in this stage.

The emitter emulates a NFC Forum Type 4 Tag. Two AIDs are registered:

| AID | Purpose |
| --- | --- |
| `D2760000850101` | NFC Forum NDEF AID, understood by standard NDEF readers |
| `F054584F4B4101` | Txoka AID, avoids the system chooser when other NDEF apps are installed |

The reader sequence is:

1. `SELECT AID`.
2. `SELECT CC` (`E103`) and `READ BINARY` of the 15-byte capability container.
3. `SELECT NDEF` (`E104`), `READ BINARY` of the two-byte NLEN and then of the message.

The reading side switches mechanism with the hub role. On **Receive** it uses
`NfcAdapter.enableReaderMode`, which hands the tag straight to the app: several vendor builds never
deliver `NDEF_DISCOVERED` intents to third-party apps, and the reader-mode callback bypasses that
dispatch, the activity chooser and the tag-scan allowlist. On **Send** it keeps
`enableForegroundDispatch` plus `CardEmulation.setPreferredService`, because reader mode turns host
card emulation off (`NfcService.computeDiscoveryParameters`) and the phone has to keep answering
tags. The two modes are exclusive, which is exactly what the role means.

Status words: `9000` success, `6A82` file or AID not found, `6A86` wrong P1/P2, `6700` wrong
length, `6986` no file selected, `6D00` unsupported instruction, `6E00` unsupported class,
`6B00` offset past the end of the file and `6985` conditions of use not satisfied (device locked
while the unlock setting is on).

## Design decisions

- **Transport abstraction.** `ContactTransport` hides whether a card arrived through real
  hardware or the demo. Only the debug demo uses the fake implementation; the product paths share
  the same codec, so the emulator exercises the real parsing logic.
- **No `INTERNET` permission.** There is nothing to sync, which makes the privacy promise easy to
  verify in the manifest and the Play listing.
- **Versioning.** The protocol version travels in the vCard, not in the NDEF structure. Absent
  property means version `0`, so payload changes never break older builds.
- **Explicit colours.** Both gradient stops are sent instead of deriving the second colour on the
  receiving side, so every device renders the same card.
- **Social handles stay bare.** The card stores `ana.ruiz`, not the full profile link, so the
  payload grows by a few bytes per network and the editor can accept either a username or a pasted
  link. `SocialHandle` normalises both into the stored form.
- **Runtime unlock rule.** The HCE service is not declared with `requireDeviceUnlock`, because the
  switch can change while the service is bound. The responder returns `6985` per APDU instead.
- **Repeated cards merge.** A received card belongs to a stored contact when the normalised phone
  (digits only), the normalised email (trimmed, lower case) or a bare social handle matches. Saving
  it again refreshes the sender's fields and bumps the received date but keeps the local note, and
  the confirm sheet says so before the user accepts. Two cards with only the same name are kept
  separately.
- **No contact write permission.** *Add to contacts* opens the system editor prefilled with
  `ContactsContract.Intents.Insert`, so the app never requests `WRITE_CONTACTS`.
- **Notes stay local.** Notes are plain text in the app database. The schema is exported to
  `app/schemas/` and committed, so every version bump must ship a `Migration`; release builds have
  no destructive fallback.

## Accessibility and localisation

- Every user-visible string lives in `res/values` and `res/values-es`; the two files have the same
  keys and the received count uses plurals. No text is hardcoded in composables.
- Icon buttons have content descriptions, and decorative icons are marked as such.
- Switch rows are single toggleable targets with `Role.Switch`, so the whole row can be activated
  by touch or screen reader, and the text wraps instead of colliding with the switch at large font
  sizes.
- Palette swatches expose "Colour preset N" with the radio button role; country rows announce the
  name and dial code instead of the flag emoji; search fields use visible labels.
- Call and email actions flow onto a second line on narrow screens or large fonts.
- Interactive elements are at least 48 dp: palette swatches, share chips, the country chip, the
  card action row and the inline NFC settings link keep a 48 dp target while the visual stays
  small.
- The contact card is one screen-reader node (`mergeDescendants`); the initials and the TXOKA
  wordmark are decorative. Received rows merge the name and the detail and expose the button role.
- Legacy card contrast is picked from the worst gradient stop and every preset reaches 4.5:1 for body
  text, which also covers the 3:1 large-text rule. The glow, avatar and contact pills are tinted
  against the text colour, so they always add contrast instead of removing it. `CardContrastTest`
  guards the presets.
- Explicit lettering is white, or `#9BA5B5` for metallic text, until the surface asks otherwise:
  materials report the mean luminance behind the lettering and the tone falls back to white or
  near-black below 2:1, a visibility floor rather than an AA target. Custom colours are painted as
  chosen. Card-face lettering scales with the fixed design frame; controls outside it follow the
  system font scale.
