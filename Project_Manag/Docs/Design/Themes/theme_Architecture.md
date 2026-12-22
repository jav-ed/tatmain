# Themes: architecture

*How a theme owns a whole look. Approved in design review on 2026-12-11 and not built yet. Ink is the default (owner, 2026-12-11); Gold Thread, Still Water and today's nine palettes, together called Classic, stay as choices.*

## What a theme owns

Three looks were drawn (`Scratch/Design/Doc_References/Theme/`, drawn again with `uv run make_theme.py` and `uv run make_a2.py`). What differs between them is what a theme has to own:

| Part | Ink | Gold Thread | Still Water |
| --- | --- | --- | --- |
| Colours, a light and a night face | paper and ink | parchment, black plates, gold | pale water, deep teal |
| Voice of titles and figures | serif | serif | light sans, very large figures |
| Surfaces and shapes | paper and rules, no cards | double frames, name plates | rounded cards, soft shadows |
| Section heading | large serif words | words between two rules | small label over a card |
| Divider | hairline | rule with three small rings | short line between ayat |
| Marks of controls (tab, slider thumb) | underline, round | diamond | filled pill, round |
| Loader | the drop | rosette | rings on water |
| Home picture | the sky of the hour | the sky under a gold plate | water |

The Islamic touch is part of a theme's own drawing (Gold Thread), so it is never forced on a reader. The shared design of buttons, rows, sheets, cards and search was drawn in Ink, so Ink and Classic take the plain parts. Classic differs by its palettes; Ink also keeps colour for time: its colour is the sky of the moment and the gold of the ayah markers.

## What no theme touches

- The Quran text and translations are shown as imported. The Arabic style, the text sizes, the translation face and the line spacing stay the reader's own settings.
- Where the imported text closes an ayah with its own end sign, nothing is drawn beside it. Otherwise the shape around the number may be the theme's.
- The type scale and the spacing are one for all themes, so each screen is proven once at large text and on a narrow phone.
- No theme moves, hides or adds a control.
- Every theme passes the contrast test (`ThemeContrastTest`).

## The options

1. **Tokens only.** A theme is data: colours, voice face, corner radius, line strength, shadow. The cheapest. It cannot draw a frame, a name plate, a rosette or another slider thumb, so looks would differ in colour and roundness only, and an ornament would be on everywhere or nowhere.
2. **Tokens and parts (recommended).** The same data and a closed list of drawn parts: page header and frame, section heading, divider, surface edge, control marks, loader, how words sit on the home picture, the shape around an ayah number. Each part has a plain default and a theme brings only what differs. The shared components ask for the part; a screen never asks which theme is on.
3. **Components per theme.** Each theme brings its own buttons, rows, sheets and cards. Any look is possible, a new layout too. Every new feature is then built and checked once per theme, and the care for large text, contrast and screen readers drifts apart.

**Direction: 2.** It holds everything the three looks drew, and the shared components, which are being redrawn now, are the places that ask for the parts, so each is written once. What is given up: a theme with its own screen layout.

## What the reader picks

The reader takes a paper, light or dark, and it stays. There are no modes to choose first (owner, 2026-12-22): "always light" is simply a light paper. One switch, **Change with the phone**, makes a pair of a light and a dark paper, and then one is chosen in each of the two rows. The stage above shows the outcome as pages under a sky: one page by day or by night, or both side by side.

Dropped: three modes as boxes, as phones or as a sky with names (a step nobody thinks in), swiping through whole pages (one paper at a time, and a pair cannot be seen), and one grid of all papers (no room to show a pair).

| **Change with the phone** | Ink | A classic paper |
| --- | --- | --- |
| off | the chosen face | the chosen paper, light or dark |
| on | both faces, as the phone says | one light and one dark paper |

- A classic palette is one face and is never drawn in the other. Turning the switch under Classic changes to the reader's palette of that face (Light and Dark until they pick others).
- The switch writes the settings the app already has (`theme`, `followSystem`, `lightTheme`, `darkTheme`), so the format of the saved file stays.
- **Ink is the default:** a new install follows the phone between Ink's two faces. An install whose saved choice is still the old default (Light, not following) moves to Ink once, and the move is marked as done in the settings. A reader who had picked Light on purpose looks the same to the app and moves too; one tap brings Classic back.

## How a theme is added

One folder under `themes/` and its lines in the two lists: the looks the reader picks from, and today's `AppTheme` with one entry per face.

```kotlin
enum class Look(val displayName: String, val parts: Parts = Parts()) {
    Ink("Ink"),
    GoldThread("Gold Thread", GoldThreadParts),
    Classic("Classic"),
}

enum class AppTheme(val displayName: String, val look: Look, val palette: ThemePalette) {
    Light("Light", Look.Classic, ClassicPalettes.light), // the nine of today keep their names
    Ink("Ink", Look.Ink, InkPalettes.light),
    InkNight("Ink night", Look.Ink, InkPalettes.night),
}
```

- `Parts` is a data class whose every part has a plain default, so a mix is a new look made with `copy` (Ink with Gold Thread's headings) and its entries in the list.
- The saved settings keep storing the name of the entry, so no saved choice needs a migration.

## What a switch costs

- Themes are built once and never change; a switch swaps one reference.
- Compose recomposes the visible screen once, because the colour and type locals are static, as today. Nothing is disposed: scroll position, open sheets, the player and the loaded text stay, and nothing is read from disk again. No `key(theme)` goes around content.
- A theme's art is built when first drawn and cached; a theme that is not chosen costs nothing.
- Owed with the build: a switch watched on a phone.

## The file tree

```
core/design/theme/
├── apply/                  puts the chosen theme around the app
│   ├── QuranTheme.kt, QuranIndication.kt
│   └── SystemBars.kt, BarOverPicture.kt
├── color/                  how the colour roles are made from a palette
│   ├── QuranColors.kt, ThemePalette.kt
│   └── Contrast.kt
├── contract/               what every theme answers
│   ├── Parts.kt            the parts and their plain defaults
│   └── parts/              one file per part
└── themes/
    ├── Look.kt             the looks the reader picks from
    ├── AppTheme.kt         every face of every look
    ├── classic/            today's nine palettes
    ├── ink/                palettes
    ├── goldthread/         palettes, parts, art/
    └── stillwater/         palettes, parts, art/
```

- A theme folder imports `contract/` and `color/`, never another theme; a mix is written in the lists.
- Only the two lists and the theme picker name a theme.
- Type stays in `core/design/typography` and the sky pictures in `core/design/scene`: a theme chooses from them and copies nothing.
