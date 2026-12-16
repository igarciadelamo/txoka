# AGENTS.md

Context and working agreement for AI agents contributing to Txoka. Read this before touching code.
If something here disagrees with the repository, trust the repository and update this file.

## What this is

Txoka is a native Android app that shares a contact card between two phones over NFC and keeps the
cards received. It is local-first: no backend, no account and no `INTERNET` permission.

- Kotlin + Jetpack Compose + Material 3, single Gradle module.
- Hilt for DI, coroutines/Flow, Room for received contacts, DataStore for profile/settings,
  libphonenumber for phone handling, Manrope as the bundled font.
- Packages: `ui/`, `domain/`, `data/`, `nfc/`, `di/`.
- Version 1.1 (`versionCode = 2`), with unreleased background/text work. Room database version 3;
  the schema is exported to
  `app/schemas/` and committed, and every version bump must ship a real `Migration` (release builds
  have no destructive fallback).

## Non-negotiable rules

1. Do not add `INTERNET` or any new permission without asking the user first.
2. Do not invent Android/NFC behaviour. Anything that needs real hardware must be verified on a
   device before it is claimed as working.
3. One branch per feature/fix. Never commit directly to `main` and never merge PRs yourself.
4. Commit as the repository's existing author. Reuse the identity already in the history:
   `git -c user.name="$(git log -1 --format=%an)" -c user.email="$(git log -1 --format=%ae)" commit ...`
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

- `ui/share/ShareScreen.kt` + ViewModel — hub: app bar actions, hero card with edit overlay, NFC
  module, privacy footer.
- `ui/profile/ProfileEditorScreen.kt` + ViewModel — one personal card in a single scroll: live
  preview, contact fields, the six looks, input validation, strict NDEF budget and delete in the
  overflow menu.
- `ui/profile/CardLookGrid.kt` — the look tiles and `CardPalette.look()`, the only card design
  choice the editor exposes.
- `ui/received/` — list, detail, notes, delete with Undo, add to system contacts, and "empty library"
  with a confirmation dialog. Transactional whole-library clear/Undo belongs to the library stage.
- `ui/receive/ReceiveConfirmScreen.kt` + ViewModel — confirmation bottom sheet after a tag is read.
- `ui/settings/` — app theme, device unlock setting, library, About, no separate licences screen.
- `ui/components/Layout.kt` — `Eyebrow`, `TxokaAppBar`, `ScreenColumn`, shared buttons.
- `ui/components/ContactCard.kt` — styled cards and the unstyled fallback.
- `ui/components/AppearanceContactCard.kt`, `CardMaterialLayer.kt`, `FinishedCardText.kt` — local
  background and lettering rendering; `CardFaceFrame.kt` fixes the design's physical ratio.
- `ui/components/CardMotion.kt`, `CardViewer.kt` — local motion lifecycle and expanded front view.
- `ui/components/Fields.kt` — `TxokaField`, `CountryChip`.
- `ui/theme/` — `Color.kt`, `Theme.kt`, `Tokens.kt` (`Spacing`, `Corners`), `Type.kt`.
- `ui/navigation/` — serializable routes and `TxokaNavHost`.
- `domain/protocol/` — pure vCard 3.0 and NDEF encoding, Type 4 Tag APDU state machine.
- `domain/profile/` — `Profile`, palettes, full V1 appearance model/codec, rendering capabilities,
  phone helpers, contrast helpers and repository interfaces.
- `domain/received/` — received contact model and repository interface.
- `nfc/` — `HceCardPublisher`, `HceResponder`, `NdefHceService`, `NfcReader`, `IncomingCards`,
  `FakeTransport`.
- `data/profile/` — DataStore profile and share-settings repositories.
- `data/received/` — Room entity, DAO, database, migrations and repository.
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

- The app theme follows Android by default. Settings offers local Light and Dark overrides.
  Keep the interface theme independent of authored card colours and the NFC payload.
- One `TxokaAppBar`:
  - `title == null` → "Txoka" wordmark (hub).
  - `title != null` → back arrow + screen title (secondary screens).
  - Surface background, 1 dp hairline (`HairlineLight = 0x3D171614`,
    `HairlineDark = 0x33FFFFFF`) and an 8 dp, 7%-black shadow.
- Hub: no bottom quick actions. A pencil overlay on the card opens the editor; a contacts icon
  (no numeric badge) sits in the app bar left of Settings.
- The hub sharing module is a two-state control (Send / Receive), not an on/off switch, because
  "stop sending" means "start receiving". The role also picks the NFC mechanism: Receive reads with
  `enableReaderMode` (needed on vendor builds that never dispatch NDEF intents to third-party apps),
  Send emulates with foreground dispatch and the preferred HCE service. The role is session only, in
  memory, and resets to Send.
  After a card arrives while receiving, the phone offers its own for 60 s with a Cancel action and a
  live countdown. Only a phone with a card arms the window; without one it keeps listening. The
  window runs on the real clock, so it keeps counting while the app is in the background and the
  countdown only shows the time that is actually left.
- Editor: one screen, one scroll, no tabs. Back discards (there is no Discard button), the footer
  is a single full-width Save, and "Delete card" lives in the app-bar overflow menu with a
  confirmation dialog. The only design choice is the background: the app paints the lettering and
  there are no tilt controls.
- Legacy cards use their historical two-colour gradient and automatic WCAG foreground. Explicit
  styles render six backgrounds, six lettering finishes, four text sizes, custom colours and four
  corners; the editor only chooses the background, so cards from other versions keep their design.
  Uncoloured text is automatic: white, or metallic `#9BA5B5`, until the painted surface drops it
  below a 2:1 visibility floor; then it falls back to white or near-black. A material is measured
  under the lettering, not over the whole face. Colours a card carries are painted as chosen.
- The face keeps ISO ID-1 proportions (85.60 × 53.98). Lettering scales with a shared design frame;
  surrounding controls follow system font scale. Motion, pause and calibration never enter STYLE.
- Accessibility baseline: 48 dp targets, content descriptions on icon-only buttons, merged
  semantics on cards and list rows, contrast checked by tests.
- Only `material-icons-core` is available; `material-icons-extended` is not a dependency.
- Landscape and wide windows: the editor and the viewer keep the card in view while their own
  content scrolls. The expanded viewer reserves separate space for controls and keeps the full
  face at its physical ratio. Other screens use `Modifier.contentWidth()` (`ContentMaxWidth` =
  560 dp) in a centred column. Sheets scroll and pin their actions in shorter landscape windows.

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
  `FakeNfcAvailability` and `FakeSimRegionSource` live in `app/src/test/.../testing/`.
- Kover enforces 95% coverage for the included logic classes (see `app/build.gradle.kts`).
- Preview sample generation reads the compiled Room version, background IDs and
  `CardAppearanceSupport` source. Only synthetic fixtures remove unavailable layers. Keep the full
  wire-contract goldens and tests for each capability combination; never adapt real app data this way.

## Emulator and manual verification

- Emulator: `Pixel_9` API 37, no NFC radio. Debug builds use NFC Kit
  (`NfcKitReceiveFlowTest`, `scripts/nfc-tap.sh --cold`) for the intent and cold-start receive paths;
  the reader-mode path still needs hardware. See `TESTING.md`.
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
- `kotlinx-coroutines-core` is declared explicitly at the catalog version. If Room's BOM resolves
  the runtime below `kotlinx-coroutines-test`, `runTest` fails with `NoSuchMethodError runBlockingK`.
- `kotlinx-serialization-json` (1.12.0) and the Kotlin compiler (2.4.21) are bumped together.
- `connectedDebugAndroidTest` uninstalls the app and clears its data; reinstall afterwards.
- NFC Kit 0.5.1: `nfc-reader` is an `implementation` dependency and `nfc-test` is debug-only
  (`debugImplementation`, JitPack scoped to `com.github.igarciadelamo.nfc-kit`).
  `:app:verifyReleaseHasNoNfcTest` runs in `check` and CI and fails if `es/igarciadelamo/nfctest`
  reaches the release APK or manifest. Simulated reader-mode reads support API 26, 30, 34, 35, 36
  and 37.
- `gh` is installed and authenticated. Push the branch, open the PR with `gh pr create` and never
  merge it.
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
