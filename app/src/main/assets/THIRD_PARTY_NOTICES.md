# Third-party notices

Txoka is licensed under GPL-3.0-only. See `LICENSE` for the full text.

The app links or bundles the following third-party components:

| Component | Licence |
| --- | --- |
| AndroidX: Activity, Compose, Lifecycle, Navigation, Room, SQLite, DataStore | Apache-2.0 |
| Kotlin, kotlinx.coroutines, kotlinx.serialization | Apache-2.0 |
| Okio | Apache-2.0 |
| Dagger Hilt, Jakarta Dependency Injection, javax.inject | Apache-2.0 |
| NFC Kit (`nfc-test`, debug builds only) | Apache-2.0 |
| libphonenumber | Apache-2.0 |
| Manrope font | SIL Open Font License 1.1 |

Full licence texts:

- Apache-2.0: `licenses/Apache-2.0.txt`
- Manrope OFL 1.1: `licenses/Manrope-OFL.txt`

The canonical copies live at the repository root. The same files are bundled under
`app/src/main/assets/` so the notices travel inside the APK, and the Manrope OFL text is also kept
in `app/src/main/res/raw/manrope_ofl.txt` so it stays attached to the font resource.

## Material artwork

The APK bundles local RGB textures, relief maps and a glass-pane atlas under
`assets/card-materials/`. The source images were generated for Txoka with OpenAI ImageGen and
edited from the approved design reference to remove typography and UI. The reference, source
PNGs, preparation details and SHA-256 provenance remain in `store/material-sources/` in the
repository. Generated artwork is not a claim of exclusive copyright. These local assets require
no network requests and are never included in an NFC payload.
