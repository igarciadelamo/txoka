# AGENTS.md

Context and working agreement for AI agents contributing to Txoka. Read this before touching code.
If something here disagrees with the repository, trust the repository and update this file.

## What this is

Txoka is a native Android app that shares a contact card between two phones over NFC and keeps the
cards received. It is local-first: no backend, no account and no `INTERNET` permission.

- Kotlin + Jetpack Compose + Material 3, single Gradle module.
- Hilt for DI, coroutines/Flow, Room for received contacts, DataStore for profile/settings and
  private library organisation, libphonenumber for phone handling, Manrope as the bundled font.
- Packages: `ui/`, `domain/`, `data/`, `nfc/`, `di/`.
- Version 1.1 (`versionCode = 2`), with unreleased background/text and library work. Room database version 3;
  the schema is exported to
  `app/schemas/` and committed, and every version bump must ship a real `Migration` (release builds
  have no destructive fallback).

## Current stage (December 2026)

This branch is the second feature in a six-part stack, based on the background/text stage
([#90](https://github.com/igarciadelamo/txoka/issues/90)). It adds private library organisation,
Cover Flow, category shelves and reflected viewing ([#91](https://github.com/igarciadelamo/txoka/issues/91)).

- Six backgrounds, independent name/contact finishes and sizes, custom colours, two/four-corner
  palettes, motion/manual controls and the expanded viewer are included.
- `CardAppearance`, `CardMosaic`, `CardEffect` and the strict V1 codec recognise the complete
  immutable contract. `CardAppearanceSupport.MOSAICS` and `.EFFECTS` are both `false`. A recognised
  unavailable layer gets a legacy-colour rendering and an explicit notice; never strip it from
  the stored or shared model to make rendering easier.
- The library adds categories, favourites, card/category ordering, search and category filters
  across Cover Flow, shelves and list. Organisation stays in its own private DataStore.
- Reflected stages keep equal space above and below the face. Both floor ends retain the category
  hues under a dark overlay; the hub card stays directly on the screen background.
- There is one personal profile and NFC-only sharing. Save remains blocked above the complete
  768-byte NDEF cap. No QR dependencies, camera permission, mosaic assets, effect renderer or
  personal-card slots belong here.
- Room 3 adds nullable appearance storage with an explicit 2→3 migration. Keep the 1→2 migration.
- Build and device results must be recorded for the revision actually tested. Historical combined
  feature screenshots and test counts are not evidence for this staged branch.

## Non-negotiable rules

1. Do not add `INTERNET` or any new permission without asking the user first.
2. Do not invent Android/NFC behaviour. Anything that needs real hardware must be verified on a
   device before it is claimed as working.
3. One branch per feature/fix. Never commit directly to `main` and never merge PRs yourself.
4. Commit author must be the project owner. Use the identity already in the history:
   `git -c user.name="Isidro Garcia" -c user.email="$(git log -1 --format=%ae)" commit ...`
5. Code, comments, commit messages, README and this file are in English. UI strings are Spanish
   and English (`values/` + `values-es/`).
6. Minimise comments; prefer clear identifiers. Use Conventional Commits (`feat:`, `fix:`,
   `chore:`, `refactor:`, `test:`, `docs:`), scoped when useful (`feat(profile): ...`).
7. Ask one crisp question when a design decision is ambiguous, then implement end to end.

## Commands

    export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"

    ./gradlew :app:assembleDebug :app:testDebugUnitTest detekt ktlintCheck
    ./gradlew :app:installDebug
    ./gradlew :app:lintDebug
    ./gradlew :app:assembleRelease :app:lintRelease   # R8 path; unsigned without keystore
    ./gradlew :app:bundleRelease                     # what gets published, if signed
    ./gradlew :app:connectedDebugAndroidTest   # uninstalls the app and wipes its data

Instrumented tests without wiping the installed app:

    ./gradlew :app:installDebugAndroidTest
    "$HOME/Library/Android/sdk/platform-tools/adb" shell am instrument -w \
      -e class es.igarciadelamo.txoka.data.received.ReceivedContactDaoTest \
      es.igarciadelamo.txoka.test/androidx.test.runner.AndroidJUnitRunner

Run `assembleDebug + testDebugUnitTest + detekt + ktlintCheck` before every commit.

## Architecture

`README.md` is the feature summary, `ARCHITECTURE.md` the design and accessibility rules,
`CARD_APPEARANCE.md` the immutable STYLE contract and staged rendering boundary, and `TESTING.md`
the build, signing and test commands.

- `ui/share/ShareScreen.kt` + ViewModel — hub: app bar actions, plain hero card with edit/expand
  actions in its section heading, NFC module and privacy footer.
- `ui/profile/ProfileEditorScreen.kt` + ViewModel — one personal card, input validation, strict
  NDEF budget and delete in the overflow menu.
- `ui/profile/AppearanceEditor.kt` — Background/Data tabs, live preview, independent lettering,
  adaptive portrait/landscape settings and motion controls.
- `ui/profile/BackgroundPalette.kt`, `CardColourPicker.kt`, `ColourDraft.kt` — colour handles,
  wheel, live colour preview, commit/cancel and retained hue.
- `ui/received/` — search/filter state, detail, notes, delete with Undo, add to system contacts and
  confirmed whole-library clear/Undo; serialized operations track contact and metadata restoration.
- `ui/library/` — Cover Flow, category shelves, list controls and the category/card organizer.
  Only the centered, uncovered card uses live motion; neighbours and thumbnails stay static.
- `ui/receive/ReceiveConfirmScreen.kt` + ViewModel — confirmation bottom sheet after a tag is read.
- `ui/settings/` — device unlock setting, library, About, no separate licences screen.
- `ui/components/Layout.kt` — `Eyebrow`, `TxokaAppBar`, `ScreenColumn`, shared buttons.
- `ui/components/ContactCard.kt` — legacy/appearance dispatch and unavailable-style notice.
- `ui/components/AppearanceContactCard.kt`, `CardMaterialLayer.kt`, `FinishedCardText.kt` — local
  background and lettering rendering; `CardFaceFrame.kt` fixes the design's physical ratio.
- `ui/components/CardMotion.kt`, `CardViewer.kt` — local motion lifecycle and expanded front view.
- `ui/components/ReflectedCard.kt` — one live face and a noninteractive pixel reflection, with
  category-coloured stages and dark tinted floors.
- `ui/components/Fields.kt` — `TxokaField`, `CountryChip`.
- `ui/theme/` — `Color.kt`, `Theme.kt`, `Tokens.kt` (`Spacing`, `Corners`), `Type.kt`.
- `ui/navigation/` — serializable routes and `TxokaNavHost`.
- `domain/protocol/` — pure vCard 3.0 and NDEF encoding, Type 4 Tag APDU state machine.
- `domain/profile/` — `Profile`, palettes, full V1 appearance model/codec, rendering capabilities,
  phone helpers, contrast helpers and repository interfaces.
- `domain/received/` — received contact model and repository interface.
- `domain/library/` — private categories, view modes, organisation and restore snapshots.
- `nfc/` — `HceCardPublisher`, `HceResponder`, `NdefHceService`, `NfcReader`, `IncomingCards`,
  `FakeTransport`.
- `data/profile/` — DataStore profile and share-settings repositories.
- `data/received/` — Room entity, DAO, database, migrations and repository.
- `data/library/` — bounded versioned codec and atomic updates in the separate
  `library_organization` preferences file; no new Room schema or migration.
- `di/` — Hilt modules.

## Data model and protocol

- `Profile(name, phone?, email?, linkedin?, instagram?, card)`. The name and at least one of the
  four detail fields (phone, email, LinkedIn, Instagram) are mandatory in the editor. **Every field
  that is present is shared**: there are no per-field sharing flags. Removed
  `sharePhone`/`shareEmail` in PR #16. Social handles are stored bare (`ana.ruiz`) and travel as
  standard `URL` properties.
- Received contacts store the sender's name, phone, email, LinkedIn and Instagram handles, palette,
  encoded appearance, note and timestamp. Appearance is nullable for legacy cards. The profile's
  appearance is stored in its existing DataStore alongside its original keys.
- Categories (name, icon, flat/two-colour background), assignments, category/card order, favourites
  and the view mode are private metadata keyed by received-contact ID. They never enter profiles,
  STYLE or NFC. Existing contacts start uncategorized; Cover Flow is the default view. Deleting a
  category unassigns its cards without deleting them. Pruning removes orphaned contact metadata.
- Whole-library clear snapshots and deletes contacts in one Room transaction. Undo restores an
  atomic batch with original IDs, preserving metadata links. Serialized ViewModel operations track
  contact and metadata restoration separately so a retry never inserts restored contacts twice.
- A repeated card matches on normalised phone (digits only), lowercased email or lowercased social
  handle. Saving it refreshes the sender's fields and bumps `receivedAt`, keeps the local note and
  returns `SaveResult.Updated`; the confirm sheet shows "You already have …" and "Update contact".
  Same-name-only cards are stored separately. Merging needs exactly one match: if the phone points
  at one stored contact and the email at another, the card is stored as a new one instead of
  overwriting either, and `match()` reports no owner.
- `ProfileRepository.delete()` clears only the `profile.*` DataStore keys; it keeps share settings
  and received contacts. The hub falls back to its empty state and HCE stops publishing.
- Payload: vCard 3.0 plus `X-TXOKA-PROTOCOL`, `X-TXOKA-CARD-ACCENT`, `X-TXOKA-CARD-ACCENT2`, optional
  `X-TXOKA-STYLE`, and a
  trailing Android Application Record naming the package so the reader opens Txoka instead of a
  chooser. A missing protocol means version 0. NDEF payload cap: 768 bytes, AAR included. Oversize
  blocks Save and HCE fails closed. Never truncate data or remove appearance to fit.
- Appearance wire IDs and optional-block positions are immutable. Unknown or malformed STYLE
  falls back atomically to legacy colours while valid contact data survives. Known mosaics/effects
  remain valid protocol values even while rendering capabilities are disabled.
- HCE AIDs: NDEF Forum `D2760000850101` and Txoka `F054584F4B4101`.
- `IncomingCards` is a queue, oldest first: the confirmation sheet shows the head, adds how many
  cards wait behind it, and ignores an identical card already queued. `save()`/`discard()` remove
  exactly the card the user acted on, so a stale tap cannot swallow the next one.
- Phone region fallback: SIM → network → locale → ES.

## UI and design system

- Theme follows the system light/dark mode. Forcing light mode was explicitly rejected; do not
  reintroduce it without asking.
- One `TxokaAppBar`:
  - `title == null` → "Txoka" wordmark (hub).
  - `title != null` → back arrow + screen title (secondary screens).
  - Surface background, 1 dp hairline (`HairlineLight = 0x3D171614`,
    `HairlineDark = 0x33FFFFFF`) and an 8 dp, 7%-black shadow.
- Hub: edit and expand actions sit in the card section heading. The face is directly on the
  screen background, without a floor or reflection. A contacts icon (no numeric badge) sits in the
  app bar left of Settings; there are no bottom quick actions.
- The hub sharing module is a two-state control (Send / Receive), not an on/off switch, because
  "stop sending" means "start receiving". The role also picks the NFC mechanism: Receive reads with
  `enableReaderMode` (needed on vendor builds that never dispatch NDEF intents to third-party apps),
  Send emulates with foreground dispatch and the preferred HCE service. The role is session only, in
  memory, and resets to Send.
  After a card arrives while receiving, the phone offers its own for 60 s with a Cancel action and a
  live countdown. Only a phone with a card arms the window; without one it keeps listening. The
  window runs on the real clock, so it keeps counting while the app is in the background and the
  countdown only shows the time that is actually left.
- Editor: back discards (there is no Discard button), the footer is a single full-width Save, and
  "Delete card" lives in the app-bar overflow menu with a confirmation dialog.
- Legacy cards use their historical two-colour gradient and automatic WCAG foreground. Explicit
  styles support six backgrounds, six lettering finishes, four text sizes and custom colours.
  White is the default text colour, except metallic `#9BA5B5`; custom colours need legibility checks.
- The face keeps ISO ID-1 proportions (85.60 × 53.98). Lettering scales with a shared design frame;
  surrounding controls follow system font scale. Motion and calibration never enter STYLE.
- Library modes are Cover Flow, category shelves (the grid icon) and list. Apply category,
  favourites and search filters across all three. Recent orders cards by received time. The
  organizer edits category names/icons/colours, orders categories/cards and moves cards. Drag
  handles have button alternatives. Preserve viewer selection and category drafts across rotation.
- Interpolate both category colours while swiping Cover Flow. The stage darkens to a floor with
  those same hues at its left and right ends. A reflected face has equal headroom and footroom;
  its mirrored pixels occupy the lower space without extra interaction or accessibility focus.
- Accessibility baseline: 48 dp targets, content descriptions on icon-only buttons, merged
  semantics on cards and list rows, contrast checked by tests.
- Only `material-icons-core` is available; `material-icons-extended` is not a dependency.
- Landscape and wide windows: the hub and editor adapt the card and controls into side-by-side
  areas. The library and expanded viewer maximise card height at the physical ratio; side rails
  keep controls clear of the face and reflection. Clip Cover Flow neighbours at the rail edge. The
  landscape viewer hides system bars and restores their previous visibility on dismissal. Other
  screens use `Modifier.contentWidth()` (`ContentMaxWidth` = 560 dp) in a centred column. Sheets
  scroll and pin their actions in shorter landscape windows.

## Licensing and About

- Project licence: `GPL-3.0-only`. Full text in `LICENSE`; third-party notices in
  `THIRD_PARTY_NOTICES.md` and `licenses/`.
- Licence texts also ship in the APK under `app/src/main/assets/`; the Manrope OFL text is in
  `app/src/main/res/raw/manrope_ofl.txt` (kept intentionally, ignored by `app/lint.xml`).
- About shows the author section, the licence summary and the Manrope attribution. There is no
  licences screen; do not reintroduce one.
- `docs/privacy-policy.md` is the policy Play Console declares, published with GitHub Pages at
  <https://igarciadelamo.github.io/txoka/privacy/> (source: `main`, folder `/docs`). Moving, renaming
  or deleting that file breaks a URL outside this repository: keep the path and the `permalink`
  front matter, and bump "Last updated" when the wording changes.
- `app_name` and `about_author` are `translatable="false"`.

## Strings

- Every user-facing string lives in `values/strings.xml` and `values-es/strings.xml`.
- `StringResourcesTest` enforces translation parity, placeholder parity and plural quantities.
  Add strings to both files in the same commit.
- No hardcoded user-facing text in Compose; previews may use sample data but should prefer
  `stringResource` when practical.

## Testing

- JVM tests live in `app/src/test/`; instrumented DAO tests in `app/src/androidTest/`.
- Pure protocol, profile, contrast, ViewModel and state logic are unit-tested.
- Compose screens are verified manually on the emulator; add Compose previews for new components.
- `FakeProfileRepository`, `FakeReceivedContactRepository`, `FakeShareSettingsRepository`,
  `FakeLibraryOrganizationRepository`, `FakeNfcAvailability` and `FakeSimRegionSource` live in
  `app/src/test/.../testing/`.
- Library tests cover private codec bounds, persistence/pruning, filters/order/favourites,
  transactional clear, original-ID batch restore and retry-safe Undo. Instrumented cases cover
  category pager changes, physical proportions, tinted floors and reflection clipping.
- Kover enforces 95% coverage for the included logic classes (see `app/build.gradle.kts`).
- Preview sample generation reads the compiled Room version, background IDs and
  `CardAppearanceSupport` source. Only synthetic fixtures remove unavailable layers. Keep the full
  wire-contract goldens and tests for each capability combination; never adapt real app data this way.

## Emulator and manual verification

- Emulator: `Pixel_9` API 37, no NFC hardware. Use the debug-only Settings row
  "Simulate an incoming card" for receive flows.
- Never claim NFC works from emulator testing.
- Helpers:

      ADB="$HOME/Library/Android/sdk/platform-tools/adb"
      "$ADB" shell cmd uimode night no     # light
      "$ADB" shell cmd uimode night yes    # dark
      "$ADB" shell uiautomator dump /sdcard/ui.xml   # inspect text/bounds
      "$ADB" exec-out screencap -p > /tmp/screen.png

- Deleting the card in testing wipes only the profile. Back it up first if needed:

      "$ADB" exec-out run-as es.igarciadelamo.txoka cat files/datastore/profile.preferences_pb > /tmp/p.pb
      "$ADB" exec-in run-as es.igarciadelamo.txoka sh -c 'cat > files/datastore/profile.preferences_pb' < /tmp/p.pb

## Known pitfalls

- Gradle is pinned to JDK 21. Detekt 1.23.8 breaks on JDK 25; always export `JAVA_HOME`.
- Room 2.6.1 fails under KSP1 with "unexpected jvm signature V". Room 2.8.5 is pinned.
- `kotlinx-serialization-json` (1.12.0) and the Kotlin compiler (2.4.21) are bumped together.
- `connectedDebugAndroidTest` uninstalls the app and clears its data; reinstall afterwards.
- Original local-environment note: "`gh` is not installed and there are no GitHub API credentials.
  You can push branches but not open PRs." Its fallback was to provide the compare URL:
  `https://github.com/igarciadelamo/txoka/compare/main...<branch>?expand=1`.
  Check the active environment: connected GitHub tools may now support issue and PR creation.
  A stacked PR targets its preceding feature branch; do not assume every feature targets `main`.
- Detekt limits functions to 80 lines and flags magic numbers outside `@Composable`/`@Preview`.
  Ktlint wants single-expression bodies on one line when they fit (120 columns max).
- Disabling an HCE service component survives reinstalls, so `TxokaApplication` re-enables
  `NdefHceService` on every start. A disabled service makes `setPreferredService` fail with
  "unknown component" and the phone silently stops sending.
- `docs/` is documentation only; only files under `app/src/main/res/` and `app/src/main/assets/`
  are packaged in the APK. Everything in `docs/` is also published by GitHub Pages, so internal
  notes, store assets and anything not meant to be public belong in `store/` or the repository
  root.
- Do not commit `local.properties`, `keystore.properties`, keystores or build outputs. Release
  signing reads `keystore.properties` from the project root; without it the APK stays unsigned.

## Roadmap

The approved stack adds working features in this order; later items are not available in this
branch. Each change keeps the full recognised V1 appearance contract.

1. [#90](https://github.com/igarciadelamo/txoka/issues/90): backgrounds and text (included).
2. [#91](https://github.com/igarciadelamo/txoka/issues/91): private library organisation and Cover Flow (this stage).
3. [#92](https://github.com/igarciadelamo/txoka/issues/92): mosaic creation, assets and rendering.
4. [#93](https://github.com/igarciadelamo/txoka/issues/93): QR sharing, scanning and import/export.
5. [#94](https://github.com/igarciadelamo/txoka/issues/94): elemental effects.
6. [#95](https://github.com/igarciadelamo/txoka/issues/95): separate Work and Leisure personal cards.

## Workflow checklist

1. `git switch main && git pull --ff-only`.
2. Create a branch: `feat/...`, `fix/...`, `chore/...`.
3. Implement end to end, with tests where testable.
4. Run `./gradlew :app:assembleDebug :app:testDebugUnitTest detekt ktlintCheck`.
5. Commit with a Conventional Commit and the required author.
6. Push the branch and send the user the compare/PR link. Do not merge.
