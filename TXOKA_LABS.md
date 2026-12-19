# Txoka Labs

**Status: proposed.** Nothing in this document is implemented. It is the record of a decision that
has two allowed outcomes, accepted or rejected, and both must be written down here before any code
lands.

## How this document closes

One of the two sections at the end, *If accepted* or *If rejected*, must be completed, and the
decision log below must gain a row. That is the whole point of the file: after it closes, nobody
should have to reconstruct why Labs exists or why it does not.

- **Accepted.** Fill the decision log, keep the document, and open the issues listed in
  *If accepted*, in that order.
- **Rejected.** Fill the decision log with the reason, and merge this document anyway as the record
  of what was considered. A rejected idea that is written down stops coming back every six months.
  If keeping the file is not wanted, close the pull request unmerged instead, but the reason still
  goes in its description: an undocumented no is the one that comes back.

## Decision log

| Date | Decision | Decided by | Reason |
| --- | --- | --- | --- |
| 2026-12-19 | Proposed | — | Experimental card designs need a gate between "everybody gets this" and "this is too much for a contact card" |

## Why

A card that carries a background and lettering is a small design surface, and some of what looks
good there is a bad default for an app whose card is read for two seconds while two people stand
next to each other. The choice is not "ship every effect" or "ship none": it is a switch that keeps
the experimental work available without making it the product.

## What Txoka Labs is

A setting in *Settings*, off by default, that unlocks card designs too experimental to ship to
everybody.

- **Off.** The editor offers only the shipped looks.
- **On.** The editor also offers the Labs designs, and the setting warns that cards made with them
  are labelled on the phones that receive them.
- **The switch controls authoring only.** A card already made with Labs renders on any phone that
  understands the format, with Labs on or off. The switch does not change what the library and the
  viewer show.

It is not a permission, a network feature, an account or a download. No `INTERNET` permission, no
runtime assets, no remote catalogue. Which designs it offers is deliberately not decided here.

## What it is not

- **Not a back door for the options we decided not to ship.** The four-corner editor, the six
  lettering finishes, the four sizes, per-layer ink colours, the manual tilt controls and the
  30-preset colour sheet stay out. Labs does not resurrect them.
- **Not a second renderer.** A Labs design goes through the same card, the same text layout and the
  same automatic lettering as every other card.
- **Not animation by default.** Nothing moves on its own: no autoplay, no blinking, no loops. The
  only motion is the sensor parallax that reacts to the phone, and a Labs design must not make it
  mandatory.

## What may enter Labs

A design is admitted only if it meets all of these. They are the reason the answer to "can we add
this effect?" is sometimes no.

1. **Fits the existing style budget.** Nothing in Labs raises the 16-byte style ceiling or the
   768-byte message.
2. **Keeps the card readable.** Automatic lettering must stay at or above 2:1 against the mean
   luminance behind it. A psychedelic surface that cannot hold a name at that ratio is out, not
   toned down.
3. **Static at rest.** No continuous animation, no autoplay, no blinking.
4. **Degrades to something recognisable.** On a phone without Labs support the card must still look
   like a card: the colours the author chose, no effects. Losing the design must never mean losing
   the contact.
5. **Ships inside the APK.** Assets are bundled, with their sources and provenance kept in
   `store/`. No runtime download, no remote catalogue.
6. **Survives a round trip byte for byte.** Through DataStore, Room, an edit and the NFC payload.
   A saved card never drifts.

## Card style V1 in brief

This is not the whole V1 contract, only what is needed to read this decision without opening
another file.

A card's design is its two base colours, which always travel as `X-TXOKA-CARD-ACCENT` and
`X-TXOKA-CARD-ACCENT2`, plus an optional style in `X-TXOKA-STYLE: 1:<base64url>`. The style refines
those colours, and a card without one is a legacy card that renders as the plain two-colour
gradient. The style bytes decode to a three-byte fixed header followed by optional blocks in a fixed
order.

| Byte | Bits | Field | Values |
| --- | --- | --- | --- |
| 0 | 0–2 | Background | 0 gradient, 1 hologram, 2 stained glass, 3 nacre, 4 brushed metal, 6 flat; 5 reserved, 7 unknown |
| 0 | 3 | Four corners | 0 two colours, 1 four; flat requires 0 |
| 0 | 4–6 | Mosaic | 0 none, 1 triangles, 2 squares, 3 Cairo pentagons, 4 five-arm stars, 5 hexagons, 6 dots, 7 escaped selector |
| 0 | 7 | Reserved | Must be 0 |
| 1 | 0–2 | Name finish | 0 plain, 1 embossed, 2 raised, 3 framed, 4 metallic, 5 bubble |
| 1 | 3–5 | Contact finish | Same six values |
| 1 | 6–7 | Name size | 0 S, 1 M, 2 L, 3 XL |
| 2 | 0–1 | Contact size | 0 S, 1 M, 2 L, 3 XL |
| 2 | 2–4 | Effect | 0 none, 1 water, 2 earth, 3 wind, 4 fire |
| 2 | 5 | Name RGB present | Adds three bytes |
| 2 | 6 | Contact RGB present | Adds three bytes |
| 2 | 7 | Reserved | Must be 0 |

The optional blocks follow in this order, and only when their bits say so:

1. One unsigned mosaic selector, only when mosaic = 7.
2. Top-right then bottom-left RGB, six bytes, only with four corners.
3. Name RGB, three bytes, only when its flag is set.
4. Contact RGB, three bytes, only when its flag is set.

There is no block for opacity, material, animation or anything else.

Four rules carry the weight here:

- **3 to 16 bytes.** Sixteen is the ceiling and a real design reaches it: selector, four corners and
  both RGB blocks.
- **Canonical or nothing.** An unknown value, a block that could have been omitted because it equals
  the finish's default colour, a length that does not match the flags, or a reserved bit set reject
  the entire extension. Nothing renders half a card. That reserved-bit rule is what V1 knows; V2 is
  allowed to define those two bits, which is why the next table lists them.
- **Rejection is safe.** The contact fields, `X-TXOKA-PROTOCOL` and the two legacy colours
  `X-TXOKA-CARD-ACCENT` and `X-TXOKA-CARD-ACCENT2` are always written, so a dropped style falls back
  to the historical two-colour gradient in the author's own colours.
- **768 bytes for the whole NDEF message,** the Android Application Record included. A 16-byte style
  costs 40 bytes once its property name and line ending are counted, and 728 + 40 is exactly 768.
  The budget is full, not tight.

## Wire contract: what Labs adds

**The marker is the style version.** A Labs appearance travels as `X-TXOKA-STYLE` with the `2:`
prefix instead of `1:`. `X-TXOKA-PROTOCOL` stays at `1`: it would only move if Labs ever carried
something that is not appearance.

That choice is deliberate and it is what makes the whole feature cheap:

- The marker costs **zero bytes**. The prefix is one character in both versions.
- A decoder that only knows V1 refuses anything that does not start with `1:`, so a phone that
  predates Labs drops the extension atomically, keeps the contact and the legacy accent colours, and
  renders the plain gradient. The behaviour required on older versions comes for free, from a rule
  that already exists.
- The badge stops being a heuristic. "Made with Labs" is a fact about the payload, not a table of
  values that someone has to keep in sync.

**The layout does not change.** Same three fixed bytes, same optional blocks, same order, same
canonical rules: V2 only gives meaning to values V1 must reject today.

| Field | Bits | Used by V1 | Available to V2 |
| --- | --- | --- | --- |
| Background | byte 0, 0–2 | 0–4, 6 (5 reserved, 7 unknown) | 5, and 7 as an escape marker |
| Mosaic | byte 0, 4–6 | 0–7, 7 is the escaped selector | Escaped selector ids with no V1 asset |
| Name finish | byte 1, 0–2 | 0–5 | 6–7, unused while finishes stay out |
| Contact finish | byte 1, 3–5 | 0–5 | 6–7, unused while finishes stay out |
| Effect | byte 2, 2–4 | 0–4 | 5–7 |
| Reserved | byte 0 bit 7, byte 2 bit 7 | Must be 0 | Free for V2 to define |

Sizes and the RGB presence flags are fully used in V1 and stay as they are. V1 labels background 7
as unknown and never writes it, which is why V2 can claim it as an escape marker.

**The 16-byte ceiling is unchanged.** An encoder must reject a style that would exceed it, so a
combination that needs a background selector, an escaped mosaic, four corners and both ink colours
does not exist rather than existing badly. That is the objective answer to which effects fit.

V2 is canonical under the same rules as V1: unknown values, reserved bits used outside their new
meaning, a block that could have been omitted, or a length mismatch reject the extension whole. It
is never half a card.

## Degradation

| Card | Phone | Result |
| --- | --- | --- |
| STYLE V1 | Any | Unchanged from today |
| STYLE V2 | Current, Labs on | Full design, badge |
| STYLE V2 | Current, Labs off | Full design, badge |
| STYLE V2 | Predates Labs | Style dropped: plain gradient in the author's two accent colours, no badge, contact and note intact |
| STYLE V2, malformed | Any | Dropped whole, same fallback as an invalid STYLE V1 |

## The badge

The badge is **drawn by the receiver, never baked into the card**. It lives outside the card face:
next to the card in a received card's detail, at the edge of the confirmation sheet and of the
expanded viewer. It carries the text "Txoka Labs" and a content description that says the card was
made with experimental design features, so it is legible to a screen reader and does not depend on
colour.

Baking it into pixels would put it in every screenshot people take and in the artwork of the card
itself, and it would still be invisible to a phone that cannot draw the design.

## Persistence and editing

- A STYLE V2 appearance is stored and re-sent exactly as received. The switch does not rewrite
  anybody's card.
- Opening the editor on a STYLE V2 card with Labs off must not silently downgrade it. Choosing a
  shipped look replaces the style whole, and that is the moment to say so once.
- Toggling Labs off removes the designs from the editor and nothing else.

## Tests this needs

- Golden vectors for V2: canonical encode, decode, re-encode equality.
- Rejection: oversize, reserved bits used outside their V2 meaning, non-canonical block, length
  mismatch.
- The degradation matrix as a table test, including a **frozen V1-only decoder** in the test set
  that must reject a V2 payload. Forward compatibility asserted against the real old code is worth
  more than a paragraph.
- Round trip byte-identical through DataStore, Room and the NDEF message.
- The 2:1 floor measured on every admitted Labs background: mean luminance behind the lettering and
  the resulting ratio.
- Badge accessibility: content description, no colour-only message, nothing over the card face.

## Open question

One, and it does not block the decision:

- **Does the author see the badge on their own card?** The badge exists for the receiver. Leaving it
  out of the hub and the editor preview means you cannot see what you are sending, which is the
  opposite of the point. Recommendation: show it there too, with the same label, so nobody is
  surprised by what arrives on the other phone. Settled in the first issue.

## If accepted

Open these in order, each referencing this document:

1. `feat(cards): recognise card style V2 and label it` — codec, badge, degradation matrix and the
   frozen V1 decoder test, exercised with synthetic V2 payloads. It lands before any design exists on
   purpose: the phones already installed have to understand the marker before the first Labs card is
   made, or that first card arrives unlabelled.
2. `feat(settings): add the Txoka Labs switch` — off by default, persisted, copy in both languages.
3. One issue per admitted design. The catalogue is not decided here.

Depends on card style V1 being the wire format in use, since V2 only adds meaning to the values
described above. No other document is needed.

## If rejected

Write the reason, and what it rules out, here. Likely reasons and what each means:

- **Too much surface for a two-second card.** Labs dies, and so does every future experimental
  design; the editor stays as it is.
- **Not worth maintaining two style versions.** The idea dies but the badge and degradation rules
  may still be reused by any future design that needs a warning label.
- **The designs are not good enough.** Labs may return when a design passes the admission criteria.
- **Not now.** Keep the document, mark it deferred with the condition that would reopen it.

Whatever the reason, these facts survive it and should not be re-derived: the style budget is
exactly full at 768 bytes, the prefix is the only free marker, and a pre-Labs decoder already
degrades an unknown style to the author's accent colours.
