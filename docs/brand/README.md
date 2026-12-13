# DESS brand assets

Logo files for **DESS — Department Exam and Schedule System**. The mark and
palette are built from [`../design/DESIGN_TOKENS.md`](../design/DESIGN_TOKENS.md);
no new colours were introduced.

## The mark

A white **D** on the primary-blue rounded tile. The gold band cuts through the
D's shoulder at the position of a scheduled slot: the letter is the department,
the tile is the record, the gold is the timetable.

The lockup pairs the tile with an **Inter Display Bold** wordmark and the
tagline "Academic management". All type is outlined, so the files render
identically on machines without Inter installed.

## Files

| File | Size | Use |
|---|---:|---|
| `logo-tile.svg` | 1024×1024 | Master app icon / avatar mark |
| `logo-tile.png` | 1024×1024 | Raster master, transparent outside the tile |
| `logo-tile-512.png` | 512×512 | PWA / store icon |
| `logo-tile-192.png` | 192×192 | Android home screen, manifest |
| `logo-tile-48.png` | 48×48 | Favicon / small UI |
| `logo-tile.vectorcraft` | — | Editable source (VectorCraft) |
| `logo-lockup.svg` | 577×228 | Primary horizontal lockup |
| `logo-lockup.png` | 1154×456 | 2× raster of the primary lockup |
| `logo-lockup-reversed.svg` | 577×228 | Reversed lockup for dark surfaces |
| `logo-lockup-reversed.png` | 1154×456 | 2× raster of the reversed lockup |
| `logo-lockup.vectorcraft` | — | Editable source (VectorCraft) |

All SVGs have transparent backgrounds. The lockup viewBox already includes the
clear space.

## Colour

| Token | Value | In the logo |
|---|---|---|
| `--dess-primary` | `#0F5FA3` | Tile |
| `--dess-accent` | `#E2991C` | Gold schedule slot |
| `--dess-text-on-primary` | `#FFFFFF` | D |
| `--dess-text` | `#0F0F0F` | Wordmark |
| `--dess-text-muted` | `#626362` | Tagline |

Contrast on white: wordmark 19.2:1, tagline 6.0:1. The white D on primary blue
is 6.6:1. All pass WCAG 2.2 AA.

## Typography

- **Wordmark** — Inter Display Bold, 128 px, tracking −0.02 em.
- **Tagline** — Inter Text Regular, 26 px, tracking +0.01 em.

Both are converted to outlines. Do not reset them in another font.

## Clear space and minimum size

- **Clear space** — 32 units on every side of the lockup (about 21% of the tile
  height). It is already inside the 577×228 viewBox; keep it when placing the
  file.
- **Lockup minimum** — 320 px wide on screen, 50 mm in print. Below that the
  tagline stops being readable.
- **Icon minimum** — 24 px where the gold slot should still read; 16 px is
  acceptable for a favicon, where the slot merges into the shoulder.

## Usage

- Use the primary lockup on white or `--dess-surface`.
- Use the reversed lockup on dark neutral surfaces (`#0F0F0F` and similar).
- Do **not** put the blue tile on `#0F5FA3`; the tile disappears. On DESS blue,
  use the white D alone or place the lockup on a light panel.
- Do not recolour, outline, stretch, rotate, or add shadows and gradients.
- Do not place white text over gold, or gold text over white (token rule).
- Do not place the lockup on a busy photo without a solid field behind it.

## Sources

The lockups are native VectorCraft 0.24.1 documents (`*.vectorcraft`), drawn via
the VectorCraft MCP server. Geometry, text outlines, and the 577×228 artboard
crop are all preserved in the source files. If the wordmark ever changes,
regenerate it from Inter and outline it again; do not leave live text in the
deliverable.
