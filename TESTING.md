# Testing and building

The commands, the signing setup and the manual checks the emulator cannot cover.

This branch contains the background/text stage only. Results from the combined-feature reference
branch, including library, QR and effect screenshots or test counts, do not validate this revision.
Record the tested commit, commands, device and outcome before claiming a check passed.

## Stage 1 working-tree verification — 5 December 2026

Before the stage 1 commit, `compileDebugKotlin`, `compileDebugAndroidTestKotlin`,
`testDebugUnitTest`, `koverVerifyDebug`, Detekt and ktlint completed successfully. The debug XML
reports contain **310 tests in 46 suites**, with zero failures, errors or skips. The Python CI
script suite passed **56 tests**. The preview/lint invocation also completed successfully; preview
XML reports contain **319 tests in 47 suites**, with zero failures, errors or skips. Debug and
release lint each report **zero errors and six warnings**.

Before integrating the NFC Kit changes from main, the
[Android 15 capture run](https://github.com/igarciadelamo/txoka/actions/runs/48943290371)
passed all 18 instrumented tests at that revision plus one temporary screenshot test. The capture branch
verified the app and permanent tests against `bff3f14` before building. The eight original PNGs
in [the README gallery](store/screenshots/readme/) use fictional data. The emulator has no NFC
hardware and the incoming card was simulated. Physical NFC and sensor checks remain separate.

## Build and checks

```sh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew detekt ktlintCheck
./gradlew :app:lintDebug
./gradlew :app:koverVerifyDebug
./gradlew :app:assembleRelease :app:lintRelease
```

The Gradle daemon JVM is pinned to 21 through `gradle/gradle-daemon-jvm.properties`, because
Detekt 1.23.8 cannot parse the version string of newer JDKs. CI runs the same tasks on every push
to `main` and on every pull request, including the release build so R8 stays verified.

## Release signing

The release build reads `keystore.properties` from the project root. Neither that file nor the
keystore is committed, and neither should live inside the repository: keep both elsewhere and backed
up twice offline, because every future upload to Play has to be signed with the same upload key.

Create the upload key once (PKCS12, RSA 4096, valid well past the 2033 Play requirement):

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
mkdir -p "$HOME/keys"
"$JAVA_HOME/bin/keytool" -genkeypair -v -storetype PKCS12 \
  -keystore "$HOME/keys/txoka-release.p12" -alias txoka \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Isidro Garcia, O=Txoka, C=ES"
```

Then `keystore.properties` in the project root. The value is a literal path: `.properties` files do
not expand `~` or `$HOME`, so write the absolute path, or a path relative to the project root:

```properties
storeFile=/absolute/path/to/txoka-release.p12
storePassword=…
keyAlias=txoka
keyPassword=…
```

Record the fingerprints once, in case a future integration needs the certificate:

```sh
"$JAVA_HOME/bin/keytool" -list -v -keystore "$HOME/keys/txoka-release.p12" -alias txoka
```

With Play App Signing this key is only the *upload* key: Google keeps the app signing key, so a lost
upload key costs a reset request, not the listing.

Publish the bundle instead of the APK:

```sh
./gradlew :app:bundleRelease
"$JAVA_HOME/bin/jarsigner" -verify app/build/outputs/bundle/release/app-release.aab
```

The signed bundle is `app/build/outputs/bundle/release/app-release.aab`. Without
`keystore.properties` the release build still runs and writes an unsigned bundle, which is what CI
checks.

## Unit tests and coverage

The JVM suite covers the protocol, the profile logic, the NFC responder and every view model.
Kover enforces a 95% line coverage gate over those layers; Compose screens and the Android-only
adapters are covered by manual checks instead. The HTML report is written to
`app/build/reports/kover/htmlDebug/index.html`.

```sh
./gradlew :app:koverVerifyDebug :app:koverHtmlReportDebug
```

The appearance codec recognises the complete V1 contract. Its future-layer golden cases must keep
passing even though `CardAppearanceSupport` disables mosaic and effect rendering. Stage-specific
coverage should verify supported background/text rendering choices, unavailable-style preservation,
DataStore round trips, Room appearance storage, atomic invalid-STYLE fallback and the exact
768/769-byte NDEF boundary. Save must stay blocked above the cap.

Preview-only sample generation selects the compiled Room version and reads background identifiers
and `CardAppearanceSupport`. Room 3 alone does not imply mosaics or effects are renderable. Missing
or invalid capability declarations fail generation. Tests cover legacy Room 2, the complete future
goldens and every staged capability combination:

```sh
python3 -m unittest discover -s scripts/ci/tests
```

Only fictional fixture bytes are adapted. Real stored and received styles must retain recognised
additional fields. Rendering a card must never change its encoded value.

## Instrumented tests

`ReceivedContactDaoTest` covers ordering, match lookup and note/delete queries against an
in-memory Room database. `TxokaMigrationTest` exercises the upgrade chain to Room 3, including the
nullable appearance column, and checks that stored cards and notes survive. Material rendering
cases exercise local assets and Canvas composition. Run them with the emulator or
device attached:

```sh
./gradlew :app:connectedDebugAndroidTest
```

Gradle uninstalls the app and its data when the run finishes. Reinstall with
`./gradlew :app:installDebug` afterwards, or run the tests without touching the installed app:

```sh
./gradlew :app:installDebugAndroidTest
adb shell am instrument -w \
  -e class es.igarciadelamo.txoka.data.received.ReceivedContactDaoTest \
  es.igarciadelamo.txoka.test/androidx.test.runner.AndroidJUnitRunner
```

## NFC device checks

Sharing and receiving need two physical phones. [`NFC_DEVICE_TEST_PLAN.md`](NFC_DEVICE_TEST_PLAN.md)
is the checklist for them, with setup, the 30 cases and the results table to fill in.

## Background and lettering checks

Use fictional contacts and record the commit, device, Android version, theme, font scale and system
animation setting. The [V1 contract](CARD_APPEARANCE.md) defines exact bytes separately from the UI.

- Create and edit all six backgrounds. Exercise two-colour and four-corner palettes, and verify
  flat has one fill and no four-corner state. Reopen saved cards and compare their colours.
- Check stained-glass joints, nacre highlights and brushed-metal direction against the approved
  material sources. At the canonical coral/cyan neutral pose, compare the base raster against its
  local RGB asset. Check palette remapping and each tilt axis separately; textures must stay
  anchored. Review composed lettering and scaled displays separately from base-raster identity.
- Independently change name/contact finishes, all four sizes and custom/default colours. Include
  long Unicode names, social-only contacts and all four contact details. Compare the editor,
  incoming confirmation, received detail and expanded viewer at the same physical proportions.
- Test colour presets, repeated wheel sessions, Select and Cancel, including black/grayscale hue
  retention. Back should discard a draft; reopening should show the saved card.
- Test sensor enable/disable, calibration and manual tilt. Rotate the editor and expanded
  viewer, background/resume the app, and verify controls do not overlap the face. Check actual
  sensitivity on physical phones; an emulator cannot establish it.
- Open an earlier preview card with additional recognised style fields. Change from a gradient
  to a flat colour and then to a textured background. Check the lettering, the live preview,
  the saved card and the expanded viewer. There must be no warning or unexpected fallback.
  Confirm the original extra fields survive editing, saving, reopening and NFC exchange.
- Upgrade an existing Room 2 library, including cards with notes, then receive styled cards and
  test sender updates and single-card delete/Undo. Keep IDs, dates, notes and appearance intact.
  Whole-library transactional clear/Undo is verified with the later library feature.
- Exchange new-to-new, old-to-new and new-to-old cards on two physical phones. Verify legacy
  diagonal fallback, Unicode fields, queueing and the unchanged unlock/return-offer rules.
  Save must reject an over-budget styled draft without truncation; HCE must never publish it.
- In Settings, choose a theme opposite to Android's. Check the system bar icons and reopen Txoka.
  Switch Android's theme and check that only System follows it. Verify the saved and received
  cards keep their colours and the selector remains available without a profile or NFC.
- Check light/dark themes, 200% font scale, TalkBack descriptions and order, 48 dp targets and
  disabled system animations. Custom text colours require manual contrast review.

The app remains a single personal profile with the searchable received list and NFC-only sharing.
Library organisation, mosaics, QR, effects and Work/Leisure flows belong to later stages.

## NFC without hardware (debug builds only)

The app uses NFC Kit 0.5.1 from JitPack: `nfc-reader` is an `implementation` dependency and
`nfc-test` is `debugImplementation`. The repository is scoped in `settings.gradle.kts` to
`com.github.igarciadelamo.nfc-kit`, the version lives in the catalog, and release and preview APKs
contain no `es.igarciadelamo.nfctest` classes. NFC Kit fabricates an NFC-A/NDEF tag inside the app
process. The preview APK keeps the Settings receive simulator; debug builds use this harness
instead, and release hides both.

What it covers:

- `foreground` and `implicit` intent delivery, including the NDEF decode into `IncomingCards`;
- the reader-mode callback through `NfcReaders` using `TagBehavior.NDEF_READ`, including
  `Ndef.connect()` and the NDEF read, on API 26, 30, 34, 35, 36 and 37;
- the cold-start trampoline (`--cold`), which launches `MainActivity` with the NFC intent;
- the invalid-payload path (`IncomingCards.reportInvalid()`).

What it does not cover:

- HCE and phone-to-phone exchange: NFC Kit has no card emulation, so Send still needs two phones;
- real NFC radio behaviour, vendor reader-mode quirks and OEM hidden-API differences: the reader
  test is simulated, so keep verifying those on hardware;
- foreground-dispatch registration: `foreground` proves the Activity handles the intent, not that
  `enableForegroundDispatch` was called.

`NfcKitReceiveFlowTest` builds the vCard with `VCardSerializer.encode`, wraps it in a `text/vcard`
record plus the AAR and checks the confirmation screen or the rejection snackbar. The reader case
assumes a fresh install with no stored card, so the hub starts in Receive; `connectedDebugAndroidTest`
uses a clean emulator in CI. It injects through the reader callback with `TagBehavior.NDEF_READ`:

```sh
./gradlew :app:installDebug :app:installDebugAndroidTest
adb shell am instrument -w \
  -e class es.igarciadelamo.txoka.nfc.NfcKitReceiveFlowTest \
  es.igarciadelamo.txoka.test/androidx.test.runner.AndroidJUnitRunner
```

The fixtures are `app/src/androidTest/resources/nfc/txoka-card.json` and `txoka-invalid.json`. The
cold-start check uses NFC Kit's own script, not a vendored copy:

```sh
NFC_KIT=/path/to/nfc-kit
"$NFC_KIT/scripts/nfc-tap.sh" --cold es.igarciadelamo.txoka \
  app/src/androidTest/resources/nfc/txoka-card.json
```

For a running app, drop `--cold` and pass a mode (`foreground`, `implicit` or `auto`):

```sh
"$NFC_KIT/scripts/nfc-tap.sh" es.igarciadelamo.txoka \
  app/src/androidTest/resources/nfc/txoka-card.json foreground
```

### Release APK check

`nfc-test` must never reach release or preview. `:app:verifyReleaseHasNoNfcTest` runs as part of
`check` and the CI job, and fails when an `es/igarciadelamo/nfctest` reference appears in the release
APK or merged manifest. To inspect a build by hand:

```sh
set -e
APK=$(find app/build/outputs/apk/release -name '*.apk' | head -n 1)
test -n "$APK"
if unzip -l "$APK" | grep -qi nfctest; then echo "nfctest entry found"; exit 1; fi
TMP=$(mktemp -d)
unzip -o "$APK" 'classes*.dex' -d "$TMP"
if grep -a -q 'es/igarciadelamo/nfctest' "$TMP"/classes*.dex; then echo "nfctest class found"; exit 1; fi
rm -rf "$TMP"
echo "release APK is clean"
```

The merged release manifest must also stay free of `NfcTestReceiver`, `NfcTestLaunchActivity` and
`nfctest-init`. The same check applies to `:app:assemblePreview` (the APK is under
`app/build/outputs/apk/preview`).

## Store kit

`store/` holds what Play Console asks for: the 512 px icon, the feature graphic, the phone
screenshots per language and [`store/play-listing.md`](store/play-listing.md), with the listing
copy, the release notes and the App content answers. `store/screenshots/readme/` keeps the
native Android overview images used in the README. Refresh them when the UI changes.
`store/material-sources/` retains approved source artwork and provenance. `docs/` is published by
GitHub Pages and is for the privacy policy only.
