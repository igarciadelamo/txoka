# Card appearance and NFC style V1

This stage adds backgrounds and lettering to one personal card and the existing received-card
list. The complete V1 appearance contract is recognised from the start, including mosaic and
effect identifiers whose creation and rendering are delivered in later features. Recognising a
wire value does not mean this branch can render it.

## Rendering available in this stage

- Background: gradient, holographic reflection, stained glass, nacre, brushed metal or flat colour.
  Non-flat backgrounds support two diagonal colours or four independent corners.
- Lettering: plain, embossed, raised, framed, metallic or bubble; S, M, L and XL; optional RGB
  colours independently for the name and contact details. Metallic renders coloured glyphs,
  an outline and moving sheen, without a metallic panel behind them.
- Motion: local sensors, calibration and manual tilt. Manual controls remain available
  without motion sensors. The expanded viewer keeps the complete front visible in both orientations.

The Background tab provides colour handles and background choices. Two-colour palettes use the
top-left and bottom-right handles; four corners also expose top-right and bottom-left. On stained
glass, nacre and brushed metal, the diagonal handles tint corresponding colours throughout the
material. Flat uses one fill. In the Data tab, Data edits contact fields and Style edits name and
contact lettering independently. Custom colour edits preview live; Select commits and Cancel
restores the opening colour.

Cards use the fixed ISO ID-1 ratio, 85.60 × 53.98 mm (about 1.586:1). A shared design frame scales
lettering and spacing with the face. Text size presets change glyph size inside that frame;
controls outside the card follow system font scale. Legacy cards have no appearance object and
retain their historical gradient and automatic contrast.

Lettering the user has not coloured is automatic, and not stored on the wire: the finish keeps its
own tone (white, or `#9BA5B5` for metallic glyphs) while it stays visible on the surface, and falls
back to white or near-black below a 2:1 floor. The floor is a safety net for invisible lettering,
not an AA target: a card that already reads keeps the look its finish promises. A material's surface is measured from the
pixels it paints under the lettering, so a bright tint, a four-corner colour or a future lighter
artwork changes the automatic tone without any change to the saved style, while a bright corner
nobody writes on is ignored. A colour the user picks is always painted as
chosen, and still needs a legibility check: artwork with strong highlights can keep white and dark
lettering close in local contrast even when the average surface passes.

Stained glass, nacre and brushed metal use local 480 × 303 RGB assets: `glass-color.rgb`,
`nacre-color.rgb` and `metal-color.rgb`. The approved reference, edited sources and provenance are
retained in `store/material-sources/`. Two unsigned eight-bit relief maps provide glass and nacre
surface normals; a 480 × 303 `glass-cells.u8` atlas gives the 24 glass panes optical orientations.
The device recolours the existing artwork and changes its lighting with both tilt axes while
texture coordinates stay anchored to the card. These materials receive no added black legibility
scrim. Artwork, relief maps, light positions and sensor readings never enter the transport.

## Cards saved in earlier previews

The editor, home screen, viewer and received cards use the background and lettering of every
valid V1 style. Other recognised fields are ignored when drawing. They remain intact in
DataStore, Room and the NFC payload, including after an edit. Preview fixture flags never
control how a saved card is displayed.

This differs from an invalid STYLE: malformed or unknown wire values reject the whole extension
according to the strict rules below, while the contact and legacy colours survive.

Preview database generation is the sole deliberate fixture adaptation. It reads the compiled
Room schema, background IDs and capability constants, then removes unavailable layer bytes from
fictional preview cards only. All other style bytes remain intact. This is not a transformation
for imported, saved or shared user cards. Full-contract golden fixtures remain covered by tests.

## Persistence and transport

The single personal profile stays in its existing preferences DataStore, including the encoded
appearance. Room version 3 adds nullable `appearance` to received contacts through the explicit
2→3 migration; older cards remain null and retain their legacy rendering. The 1→2 migration is
kept. IDs, contact fields, private notes and dates survive upgrades and sender updates.

The first NDEF record remains MIME `text/vcard`, carrying vCard 3.0. The Android Application Record
for `es.igarciadelamo.txoka` follows it. `X-TXOKA-PROTOCOL:1`, AIDs, APDUs, unlock rules and NFC
permissions are unchanged. This stage has no QR transport, camera permission or QR dependencies.

`X-TXOKA-CARD-ACCENT` and `X-TXOKA-CARD-ACCENT2` remain present. For four corners they carry the
top-left and bottom-right colours, giving older readers a complete diagonal fallback.

The optional extension is one unfolded ASCII property:

```text
X-TXOKA-STYLE:1:<unpadded-base64url>\r\n
```

The complete NDEF message, including STYLE, record headers and the AAR, must fit **768 bytes**.
The Type 4 file's two-byte NLEN is additional, allowing a 770-byte file. An oversized draft cannot
be saved; HCE fails closed. Never drop style or truncate contact fields to fit.

The extension has three fixed bytes and up to 13 optional bytes. Including the property prefix
and CRLF, it occupies 22–40 bytes. A 15-byte ordinary style costs 38 bytes; a 16-byte escaped
mosaic style costs 40. Crossing the NDEF short-record boundary can add three bytes, so the maximum
marginal cost is 43 bytes. With unchanged record framing, a 728-byte message plus a 40-byte
property fits; 729 plus 40 does not. Background selection does not change optional-block positions.

## Fixed header

All identifiers are explicit wire values. Do not use enum ordinals.

| Byte | Bits | Field | Values |
| --- | --- | --- | --- |
| 0 | 0–2 | Background | 0 gradient, 1 hologram, 2 stained glass, 3 nacre, 4 brushed metal, 6 flat; 5 reserved, 7 unknown |
| 0 | 3 | Four corners | 0 two colours, 1 four; flat requires 0 |
| 0 | 4–6 | Mosaic | 0 none, 1 triangles, 2 squares, 3 Cairo pentagons, 4 adapted five-arm stars, 5 hexagons, 6 dots, 7 escaped selector |
| 0 | 7 | Reserved | Must be 0 |
| 1 | 0–2 | Name finish | 0 plain, 1 embossed, 2 raised, 3 framed, 4 metallic, 5 bubble |
| 1 | 3–5 | Contact finish | Same six values |
| 1 | 6–7 | Name size | 0 S, 1 M, 2 L, 3 XL |
| 2 | 0–1 | Contact size | 0 S, 1 M, 2 L, 3 XL |
| 2 | 2–4 | Effect | 0 none, 1 water, 2 earth, 3 wind, 4 fire; others reserved |
| 2 | 5 | Name RGB present | Adds three bytes |
| 2 | 6 | Contact RGB present | Adds three bytes |
| 2 | 7 | Reserved | Must be 0 |

Optional blocks follow in this exact order:

1. One unsigned selector byte, only when mosaic = 7.
2. Top-right RGB, then bottom-left RGB: six bytes, only with four corners.
3. Name RGB: three bytes, only when its flag is set.
4. Contact RGB: three bytes, only when its flag is set.

There is no independent mosaic material, opacity, ink pair or animation block. RGB bytes are R, G,
B. An explicit text colour equal to its finish's default is encoded by omitting its flag and block.
Such a block on input is noncanonical and invalidates the extension.

## SVG selectors

Only these exact selectors are valid; gaps are not accepted. They are recognised protocol IDs in
this stage; mosaic creation, rendering and assets arrive in the later mosaic feature. SVG paths
and metadata never travel over NFC. IDs must not be reused for unrelated artwork after a writer ships.

| Selector | Asset ID |
| ---: | --- |
| 160 | nature-fish |
| 161 | nature-birds |
| 162 | nature-reptiles |
| 192 | geo-truchet-labyrinth |
| 193 | geo-truchet-double-tracks |
| 194 | geo-orthogonal-labyrinth |
| 195 | geo-bauhaus-quarter-rounds |
| 196 | geo-sine-wave-moire |
| 197 | geo-sawtooth-waves |
| 198 | geo-herringbone-chevrons |
| 199 | geo-diamond-vibrations |
| 200 | geo-concentric-orbitals |
| 201 | geo-vesica-piscis-lattice |
| 202 | geo-honeycomb-cartography |
| 203 | geo-isometric-cube-fields |
| 204 | geo-hexagon-pinwheels |
| 205 | geo-equilateral-fractals |
| 206 | geo-triangular-turbines |
| 207 | geo-rhombus-mirrors |
| 208 | geo-eightfold-starwork |
| 209 | geo-twelvefold-zellige |
| 210 | geo-interlocking-greek-crosses |
| 211 | geo-optical-woven-grid |

## Compatibility and rejection

A missing STYLE preserves the legacy foreground calculation. A writer may omit an explicit style
only if the entire result is equivalent to legacy, including the foreground. A three-byte header
must still be written when explicit white differs from legacy's automatic dark text.

Reject the whole STYLE, while retaining a valid contact and its legacy colours, for an unknown
version, duplicate property, unknown selector, reserved bit or value, invalid/noncanonical Base64url,
missing or trailing byte, flat plus four corners, or an explicit default RGB block. Length is
derived from the header; membership in a list of possible lengths is insufficient.

Earlier browser-only drafts of V1 were never production writers and are not compatibility targets.
Do not guess which draft a byte string belongs to. After the first writer ships, incompatible
changes require a new appearance version.

Background IDs 0, 1 and 6 and all existing byte positions remain immutable. IDs 2, 3 and 4 now identify
stained glass, nacre and brushed metal; they do not change the appearance or contact version. Readers
that predate these materials treat the unfamiliar background as an invalid STYLE and display the
complete contact with its legacy diagonal colours. IDs 5 and 7 still reject the whole extension,
including otherwise valid mosaic, text and corner blocks.

## Golden examples

These strings exclude the property's terminating CRLF.

| Meaning | Raw bytes (hex) | Property |
| --- | --- | --- |
| Gradient, plain M name, bubble M contact | `00 68 01` | `X-TXOKA-STYLE:1:AGgB` |
| First supplied SVG, hologram, earth | `71 68 09 C0` | `X-TXOKA-STYLE:1:cWgJwA` |
| Last supplied SVG, flat, fire | `76 68 11 D3` | `X-TXOKA-STYLE:1:dmgR0w` |
| Bubble M name and contact | `00 6D 01` | `X-TXOKA-STYLE:1:AG0B` |
| Independent name/contact styles, sizes and RGB | `00 11 23 12 34 56` | `X-TXOKA-STYLE:1:ABEjEjRW` |
| Maximum style: four-corner hologram, SVG 211, fire, custom text colours | `79 D4 73 D3 01 02 03 04 05 06 07 08 09 0A 0B 0C` | `X-TXOKA-STYLE:1:edRz0wECAwQFBgcICQoLDA` |
| Stained glass, plain M name, bubble M contact | `02 68 01` | `X-TXOKA-STYLE:1:AmgB` |
| Nacre, plain M name, bubble M contact | `03 68 01` | `X-TXOKA-STYLE:1:A2gB` |
| Brushed metal, plain M name, bubble M contact | `04 68 01` | `X-TXOKA-STYLE:1:BGgB` |
| Maximum style with stained glass | `7A D4 73 D3 01 02 03 04 05 06 07 08 09 0A 0B 0C` | `X-TXOKA-STYLE:1:etRz0wECAwQFBgcICQoLDA` |
| Maximum style with nacre | `7B D4 73 D3 01 02 03 04 05 06 07 08 09 0A 0B 0C` | `X-TXOKA-STYLE:1:e9Rz0wECAwQFBgcICQoLDA` |
| Maximum style with brushed metal | `7C D4 73 D3 01 02 03 04 05 06 07 08 09 0A 0B 0C` | `X-TXOKA-STYLE:1:fNRz0wECAwQFBgcICQoLDA` |

## Verification boundary

The tables describe the full recognised contract. Goldens containing mosaics or effects verify
codec compatibility; they do not claim those renderers are available. Background/text creation,
legacy fallback, unavailable-style preservation, persistence and exact 768/769-byte limits need
checks against this branch. See [`TESTING.md`](TESTING.md) for the commands and manual matrix.
Historical combined-feature test counts and screenshots do not validate this staged revision.
Physical NFC interoperability, sensor response and visual/accessibility behaviour require their
own recorded device checks.
