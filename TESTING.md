# Testing and building

The commands, the signing setup and the manual checks the emulator cannot cover.

This branch contains backgrounds/text and the library stage. Results from the combined-feature
reference branch, including library, QR and effect screenshots or test counts, do not validate this
revision. Record the tested commit, commands, device and outcome before claiming a check passed.

## Stage 2 verification

The integrated library stage passes 367 debug JVM tests in 52 suites, with zero failures,
errors or skips. Debug and instrumented Kotlin compilation, the 95% Kover gate, Detekt,
ktlint and debug lint pass. Lint reports zero errors and nine warnings.
Instrumented tests were compiled, not run; no new downloadable Preview APK was requested.
Device rendering and new screenshots remain pending for this extracted revision.

## Stage 1 working-tree verification — 5 December 2026

Before the stage 1 commit, `compileDebugKotlin`, `compileDebugAndroidTestKotlin`,
`testDebugUnitTest`, `koverVerifyDebug`, Detekt and ktlint completed successfully. The debug XML
reports contain **310 tests in 46 suites**, with zero failures, errors or skips. The Python CI
script suite passed **56 tests**. The preview/lint invocation also completed successfully; preview
XML reports contain **319 tests in 47 suites**, with zero failures, errors or skips. Debug and
release lint each report **zero errors and six warnings**.

The instrumented sources were compiled, not run. No APK was assembled for this verification.
Device rendering, sensor and physical NFC checks remain separate. These counts describe the
background/text working tree based on `c045c40`; later stages require their own results.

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
unavailable fields; rendering them with a notice must not change their encoded value.

Library JVM coverage exercises the versioned codec and corruption bounds, private DataStore
round trips, pruning, category/card order, filters and favourites. Clear/Undo cases cover original
IDs, arrivals while Undo is pending, metadata failure and retry, and atomic batch failure. These
cases must pass against the integrated stage rather than a combined-feature reference checkout.

## Instrumented tests

`ReceivedContactDaoTest` covers ordering, match lookup, note/delete queries, transactional clear
and atomic restore against an in-memory Room database. `TxokaMigrationTest` exercises the upgrade
chain to Room 3, including the nullable appearance column, and checks that stored cards and notes
survive. Material cases exercise local assets and Canvas composition. `CardProportionsTest` also
compares library text scaling; `CardReflectionTest` checks live reflection pixels, tinted floor
ends and landscape clipping; `LibraryCategoryPagerTest` checks filtered/reordered pager actions.
These sources require device execution in addition to compilation. Run them with an emulator or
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
- Receive a valid style containing a recognised mosaic or effect. Confirm the availability notice
  and legacy-colour fallback. Save, reopen, update, and edit supported fields without losing the
  original unavailable layer's encoded values. No creation controls for those layers should appear.
- Upgrade an existing Room 2 library, including cards with notes, then receive styled cards and
  test sender updates and single-card delete/Undo. Keep IDs, dates, notes and appearance intact.
  Also run the library clear/Undo cases below.
- Exchange new-to-new, old-to-new and new-to-old cards on two physical phones. Verify legacy
  diagonal fallback, Unicode fields, queueing and the unchanged unlock/return-offer rules.
  Save must reject an over-budget styled draft without truncation; HCE must never publish it.
- Check light/dark themes, 200% font scale, TalkBack descriptions and order, 48 dp targets and
  disabled system animations. Custom text colours require manual contrast review.

## Library and reflected-view checks

- Upgrade a library with existing contacts: all start Uncategorized and Cover Flow is the default.
  Create flat and two-colour categories, edit names/icons/colours, order categories/cards and mark
  favourites. Reopen the app to verify private organisation and the selected mode persist.
- Switch among Cover Flow, category shelves (the grid icon) and list. Combine search, category and
  favourites filters; use Recent ordering. Shrink and expand results repeatedly, reorder or remove
  the centered card, and verify arrows and expanded-card actions still refer to the displayed card.
- Swipe between categories with distinct colours. Compare both ends of the top stage and dark floor:
  the floor must retain each end's hue, with one matching hue for flat categories. Check shelf label
  backgrounds and expanded library cards. Confirm the hub has no floor or reflection.
- In portrait and landscape, compare headroom and footroom around the reflected face. Keep the
  complete face and reflection clear of the side controls; neighbours must not draw over the
  navigation rail. Dismiss the landscape viewer and confirm system bars return to their prior state.
- Rotate with an expanded card or category draft open. Confirm selection and edits survive.
  Background/resume the app, disable system animations, and check that covered cards and shelf
  thumbnails stay static. Check TalkBack does not focus a duplicate reflected card.
- Delete a category without losing contacts. Delete one contact and Undo. Empty the library,
  receive another card while Undo is pending, then Undo: verify original IDs, dates, notes, style,
  category assignments, favourites and ordering, with the new arrival retained. Verify failed
  metadata restore can retry without duplicating already-restored contacts.

The app remains a single personal profile with NFC-only sharing. Mosaic rendering, QR, elemental
effects and Work/Leisure flows belong to later stages.

## Store kit

`store/` holds what Play Console asks for: the 512 px icon, the feature graphic, the phone
screenshots per language and [`store/play-listing.md`](store/play-listing.md), with the listing
copy, the release notes and the App content answers. `store/screenshots/readme/` keeps the
downsized historical overview images. They predate this staged branch and are not embedded as
current screenshots. Combined-feature library galleries also do not validate this branch. Fresh
captures should bind evidence to the exact source revision and record device execution separately.
`store/material-sources/` retains approved source artwork and provenance. `docs/` is published by
GitHub Pages and is for the privacy policy only.
