# Card design: what ships

**Status: every row below is undecided.** This document takes one large change and splits it into
the features it actually contains, so each can be accepted, gated behind Labs or cut. The wire
contract is a consequence of those rows, not the other way round: nothing is fixed on the wire
until the rows say what is shipped.

## What is being decided

The card design work arrives as a single change: 120 files, 7,177 lines added, 1.5 MB of artwork,
mixing a foundation, six backgrounds, typography, colour editing, motion, a full-screen viewer, an
app theme and two protocol fixes. Accepting it whole means accepting a design tool; rejecting it
whole throws away the parts that are cheap and safe. Neither is the only option.

## How a row closes

Each feature gets exactly one disposition:

- **Ship.** Offered by the editor for everybody, from the first release that carries it.
- **Labs.** Shipped, but offered only when the Labs switch is on. A card made with it is labelled on
  the phones that receive it, so the design can exist without becoming the default.
- **Cut.** Not shipped. The reason is written down, because a "no" without a reason is the one that
  comes back.

Labs only gates what you can **design**. Anything that changes how a card is read or stored (A, K,
N) either ships or is cut; hiding it behind a switch would mean two kinds of card nobody can
predict. A row cannot be cut while an accepted row depends on it: cutting a dependency cuts its
dependants.

## Inventory

Letters are for referring to rows in review. "Wire" is what the feature would put on the NFC
payload; "none" means it only changes what is drawn, stored locally or how the editor is arranged.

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
| O | Documentation | The appearance contract and the updates to README, ARCHITECTURE, AGENTS, TESTING and the changelog | ≈500 lines | whatever ships | None |

## Decisions

| | Disposition | Reason |
| --- | --- | --- |
| A | pending | |
| B | pending | |
| C | pending | |
| D | pending | |
| E | pending | |
| F | pending | |
| G | pending | |
| H | pending | |
| I | pending | |
| J | pending | |
| K | pending | |
| L | pending | |
| M | pending | |
| N | pending | |
| O | pending | |

A row marked *ship* or *Labs* becomes one issue, opened in dependency order. A row marked *cut*
gets no issue, and its reason stays here.

## What the dispositions do to the wire

Three rules, and they follow the table rather than precede it.

**Shipped features spend values, not bytes.** The style's fixed header already reserves a value for
every feature in the list, so any subset can ship: the values of the features that do not ship stay
reserved and are simply never written. Nothing has to be renumbered when a later row changes its
mind.

**Labs features spend a version.** A design that only some phones should be able to make is marked
with the style version, `X-TXOKA-STYLE: 2:`, instead of a new property or a reserved bit. It costs
zero bytes, and a phone that predates it already drops the whole extension and falls back to the
author's two accent colours, which is exactly the "older versions show it without the effects"
behaviour that this idea needs. A phone that knows the format renders the design whether its own
Labs switch is on or off, and labels it.

| Card | Phone | Result |
| --- | --- | --- |
| Style 1 | Any | Unchanged |
| Style 2 | Current, Labs on | Full design, label |
| Style 2 | Current, Labs off | Full design, label |
| Style 2 | Predates Labs | Design dropped: plain gradient in the author's colours, no label, contact intact |

The label is drawn by the receiver and never baked into the card: a small "Txoka Labs" badge beside
a received card, on the confirmation sheet and at the edge of the viewer, with a content
description for screen readers.

**Cut features cost nothing.** No code, no tests, no bytes. Their values stay reserved.

**The budget is the ceiling on all of this.** 16 bytes per style, 768 per NDEF message, and the
worst card already fills both. A feature has to fit in values that already exist, not in extra
bytes. Four corners is the row that spends the last six bytes, so any future feature that wants a
block of its own can only arrive by taking those.

## Decided so far

- 2026-12-19, Labs marker: a gated design travels as style 2, not as a new property and not as a
  reserved bit. Zero bytes, and phones that predate it already degrade safely.
- 2026-12-19, label: drawn by the receiver, outside the card face, never part of the artwork.
- 2026-12-19, Labs off: a style 2 card still renders in full and is labelled; the switch only
  changes what can be designed.

## Open question

One, and it does not block the rows:

- **Does the author see the label on their own card?** The label exists for the receiver. Leaving it
  out of the hub and the editor preview means you cannot see what you are sending.
  Recommendation: show it there too. Settled in the issue that builds the label.

## Closing

When every row has a disposition and a reason where one is needed, this document is the record: the
accepted rows are the issues, the cut rows are the reasons not to reopen them, and the change that
started this can close with nothing lost.
