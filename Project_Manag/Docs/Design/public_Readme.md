# Design: the public README

The [README](../../../README.md) is often someone's first encounter with Tatmain. The standard in [DESIGN.md](../../../DESIGN.md) applies here in full. A reader should feel welcome, recognise what the app offers and know how to try it or visit the website, even on a small phone.

## What deserves the most care

The first impression comes from the painting, the lettering and the few words beside them. Look just as closely at the space between the links, the last line of a paragraph on a phone, the clarity of the installation steps and the way we thank people. Beauty belongs in those details too.

- **Welcome.** Write in [our voice](../Brand/voice.md). The opening line is our own reflection. Keep it distinct from the [reference behind the name](../Brand/app_Name.md). Follow the [rules for honouring the words of Ar-Rahman](../Brand/honoring_The_Quran.md) and the [Quran text boundary](../Decisions/quran_Text_Boundary.md) in every medium. Use intact app captures. Never recreate, retouch, obscure or animate an ayah or its translation.
- **Two clear choices.** Give the Android release and the website equally legible links near the top. Use `releases/latest` for the [numbered release](../Release/build_A_Release.md). Keep the rolling test build in the developer section. Keep platform and store availability visible. Put the file explanation and help together where someone installing the app can find them.
- **One still per feature, motion folded away** (owner, 2026-12-20). A feature shows one clear picture, which may itself be a short loop when the motion is the point (the Qibla guide). A further moving demo sits in a closed `<details>` right below it, so the page stays calm and the reader opens it by choice. A closed section still downloads its pictures, so keep each loop light (Hosting, `Project_Manag/Docs/Projects/Tatmain/Readme/github_Display.md`).
- **Show everyday use.** Let people see the reader, listening controls, Home and the adhan at a useful size. Choose real screens without personal details. Each preview opens the original view at a larger size. A single clear example is worth more than a gallery someone has to magnify.
- **Trust and gratitude.** Keep privacy, offline use and credits accurate. Name the people and institutions behind the work. An optional funding answer belongs with the explanation of the work. Keep it plain and free of promotional artwork. Finish with a way to reach us privately, direct developer links and the licence.

## Keeping the artwork coherent

Explore several compositions when the design changes. Combine ideas only when each has a distinct job. The arch gives Tatmain a recognisable shape, while the theme changes the light inside it. The two links echo the arch and keep the same positions. A few quiet dividers carry the design through the page. Leave enough space for the eye to rest.

The finished opening artwork is in `opening/` of the README pictures (below). The light SVG frames Sunlit courtyard, drawn with the app's landscape shader. The dark SVG frames a recording of Andalusia from Android. Both use Tatmain's [wordmark](../Brand/app_Name.md#the-wordmark). The two link illustrations use the website's Hedvig Letters Serif and Figtree lettering. Keep their visible labels and accessible names in agreement.

Keep the SVGs self-contained. Each arch has a matching still WebP for reduced motion. In the README's `picture`, put the combined dark and reduced-motion choice first, then the still light choice, then dark, with light as the default. When an arch changes, render its still again from the SVG with motion reduced. Keep the first frame beautiful and leave the surrounding reading surface still.

## Where the pictures live

No README picture is in git (owner, 2026-12-20): the text stays here, and every picture, loop and video is hosted on g12 at `https://assets.tatmain.javedab.com/readme/<name>-<fingerprint>.webp` (or `.svg`). GitHub shows them through its image proxy. A file there is never replaced or removed, because older READMEs in git history still name it. Kept in git instead, the pictures would make every clone heavier with each new version.

The originals are in Quran_Resources, `Images/Readme/Originals/`, sorted by README part: `opening/` (arches, the two links, divider, contact mark), `screens/` (each app capture as `<name>.webp` with its smaller `<name>-preview`), `gallery/`, `designs/` (a composed picture of a feature that shows no app screen, such as the three prayer notification designs) and `motion/` (a short silent demo as MP4, which becomes a looping animated WebP and a still for reduced motion). To add or change one, put the original there and run `just readme-publish` in Quran_Resources: it turns a PNG in `screens/` into lossless WebP, so a capture of an ayah keeps every pixel, any other PNG into the smaller of lossless and lossy WebP, names each file by its fingerprint, uploads and checks it. Its `Images/Readme/Hosted/readme/manifest.json` gives the address to write into the README. How Tatmain is hosted: Hosting, `Project_Manag/Docs/Projects/Tatmain/linker_Tatmain.md`.

A moving demo: the options, sizes and recommendation are in Hosting, `Project_Manag/Docs/Projects/Tatmain/Readme/videos.md`, and what GitHub shows of pictures and videos in `Readme/github_Display.md` beside it.

Only the selected public README pictures are hosted. Working captures and design studies stay in Scratch. Check the source, permission and credit for everything visible, including a reciter's portrait in a small player. Preserve [third-party notices](../../../NOTICE).

## Review before publication

Run `uv run Code/Development/Brand/Readme/preview.py` from the repository root. It renders the current Markdown and embeds the hosted pictures, read from Quran_Resources' local copy, in `Scratch/Design/Doc_References/README/Tatmain.html`. The controls belong to the preview. GitHub renders the README itself. To capture it with `playwright-cli`, serve the folder (`python3 -m http.server --bind 127.0.0.1 --directory Scratch/Design/Doc_References/README`), because it refuses `file:` addresses.

1. Review the full page in light and dark at desktop width and on narrow phones, including 390 and 320 CSS pixels. Check the lettering, colour contrast, line breaks, margins and stacking. Nothing should require horizontal scrolling.
2. Try the banner, both main links, the screenshot links and every disclosure. Check the accessible names with images hidden. Keep explanations, contact and installation steps in real text. Give decorative artwork empty alt text.
3. Check both arches with normal and reduced motion. Watch the loop boundary and compare the still composition. If a detail competes with the words or either choice, simplify it.
4. Run the Markdown link checks and verify the external destinations. Compare installation and release claims with the public APK, the app and the website. After an authorised publication, verify the live GitHub page too. Its handling of themes, images and motion can differ from a local preview.
