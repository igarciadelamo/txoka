# Txoka Labs

**Status: template.** No row is decided. Each feature below is settled one at a time, in
conversation, and the row records what was decided and why.

## What this is

The card design work arrives as one change of 120 files and 7,177 added lines that mixes a
foundation, six backgrounds, typography, colour editing, motion, a viewer, an app theme and two
protocol fixes. This document splits it into the features it contains so each can be decided on its
own. The wire is a consequence of the rows, not the other way round: nothing is fixed on the payload
until a row says what is shipped.

## What the Labs switch is

A setting in *Settings*, off by default, that unlocks the experimental designs for **authoring**.

- **Off.** The editor offers only the shipped looks.
- **On.** The editor also offers the Labs designs, and the setting warns that a card made with them
  is labelled on the phones that receive it.
- **It never changes what you can receive.** A card already made with Labs renders on any phone that
  understands the format, whether its own switch is on or off. The switch decides what you can make,
  not what you can see.

It is not a permission, a network feature, an account or a download. No `INTERNET` permission, no
runtime assets, no remote catalogue.

## How a row closes

One disposition per row:

- **Ship.** The editor offers it to everybody, in the release that carries it. No switch, no label.
- **Labs.** It ships in the app, but the editor offers it only when the Labs switch is on, and a card
  made with it is labelled on the receiving phone. For designs whose risk is taste rather than cost.
- **Cut.** It does not ship: the code is not merged, and the reason is written down so the question
  does not come back. Its wire value stays reserved, so changing your mind later renumbers nothing.

Labs only gates what you can **design**. Anything that changes how a card is read or stored (A, K,
N) either ships or is cut; hiding it behind a switch would create two kinds of card nobody can
predict.

A row marked *ship* or *Labs* becomes one issue. A row marked *cut* gets no issue. A row cannot be
cut while an accepted row depends on it.

## Inventory

Letters are for referring to rows in review. "Wire" is what the feature would put on the NFC
payload; "none" means it only changes what is drawn or how it is stored.

| | Feature | What it is | Weight | Depends on | Wire |
| --- | --- | --- | --- | --- | --- |
| A | Style model and storage | A card design as data: background, mosaic, effect, two lettering styles and two extra corner colours, encoded in 3–16 bytes, saved with the personal card and with every received one (Room 3, migration 2→3) | ≈1,200 lines with tests | — | New `X-TXOKA-STYLE` property |
| B | Six backgrounds | Gradient, hologram, stained glass, nacre, brushed metal and flat. The three materials are lit on the phone from 480×303 artwork, two relief maps and a glass cell atlas | ≈1,750 lines + 1.5 MB assets | A | One value each |
| C | Lettering finishes and sizes | Six finishes (plain, pressed, raised, frame, metal, bubble) in four sizes, chosen separately for the name and for the contact details | ≈350 lines + strings | A | 3 + 2 bits per layer |
| D | Per-layer text colour | An optional colour for the name and another for the contact details, defaulting to the finish's own | ≈100 lines, shares C's files | A, C | One flag and 3 bytes per layer |
| E | Four corners and material tints | Two extra corner colours, four handles on the card, and the diagonal handles tinting the artwork on the materials | ≈200 lines | A, B | 1 bit and 6 bytes |
| F | Colour editor | Handles on a miniature card, 30 presets, hue/saturation/brightness and a HEX field | ≈420 lines | A | None |
| G | Sensor motion | The card tilts with the phone, with calibration and smoothing | ≈340 lines | B | None |
| H | Manual tilt | A joystick, four tilt buttons and a sensor/manual switch, for phones without a motion sensor | ≈330 lines | G | None |
| I | Full-screen viewer | The card expands to immersive full screen and keeps its physical proportions in both orientations | ≈360 lines | — | None |
| J | Editor structure | Background/Data tabs, Data/Style and Name/Contact chips, one scroll per tab | ≈1,200 lines with tests | A–H | None |
| K | Received cards keep the design | A received card is drawn with the design its sender chose, in the list, the detail and the confirmation sheet | ≈180 lines, shares A's Room column | A, B | None |
| L | App theme | System, Light or Dark, remembered on the phone, with the system bars following | ≈240 lines with tests | — | None |
| M | Mosaics and effects on the wire | Seven mosaic identifiers and five effects recognised and carried, never drawn; fixture cards exercise the paths | ≈100 lines + fixtures | A | 1 bit and a selector, 3 bits |
| N | Protocol hardening | NDEF property lengths read safely and an address pattern on the email field | ≈100 lines with tests | — | None |

## Decisions

| | Disposition | Reason | Issue |
| --- | --- | --- | --- |
| A | pending | | |
| B | pending | | |
| C | pending | | |
| D | pending | | |
| E | pending | | |
| F | pending | | |
| G | pending | | |
| H | pending | | |
| I | pending | | |
| J | pending | | |
| K | pending | | |
| L | pending | | |
| M | pending | | |
| N | pending | | |

## What a disposition changes on the wire

**Ship spends values.** The style's fixed header already reserves a value for every feature in the
list, so any subset can ship: the values of the features that do not ship stay reserved and are
never written. Nothing is renumbered when a later row changes its mind.

**Labs spends a version.** A design only some phones should be able to make is marked with
`X-TXOKA-STYLE: 2:`. It costs zero bytes, and a phone that predates it already drops the extension
and falls back to the author's two accent colours, which is exactly "older versions show it without
the effects". A phone that knows the format renders it with its own Labs switch on or off, and
labels it.

| Card | Phone | Result |
| --- | --- | --- |
| Style 1 | Any | Unchanged |
| Style 2 | Current, Labs on | Full design, label |
| Style 2 | Current, Labs off | Full design, label |
| Style 2 | Predates Labs | Design dropped: plain gradient in the author's colours, no label, contact intact |

The label is drawn by the receiver, never baked into the card: a "Txoka Labs" badge beside a received
card, on the confirmation sheet and at the edge of the viewer, with a content description for screen
readers. Whether the author also sees it on their own card is still open.

**Cut costs nothing.** No code, no tests, no bytes; the value stays reserved.

**The budget bounds all of it.** 16 bytes per style, 768 per NDEF message, and the worst card fills
both. A feature has to fit in values that already exist, not in extra bytes. Four corners spends the
last six bytes, so any future block of its own arrives by taking those.
