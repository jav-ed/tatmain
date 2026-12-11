# Prayer figure: the faceless man in white who prays

Everything about the 3D figure of a man praying lives in this folder (owner, 2026-10-12). It began as a wish for the line "Prayer times" on the main menu: a figure who makes takbeer with the hands at the ears. The owner then asked for realistic clothes, a white shalwar kameez with a green crescent, and later for the two fard rak'ahs of Fajr as an animation. The figure is made in Blender with our own scripts, so every picture of it can be made again.

**State on 2026-10-12.** The **still picture is built** and sits on the main menu (a bust of the figure in takbeer, in a small rounded portrait on the line "Prayer times", checked in Light and Dark). The **animation of the prayer is parked**: the poses and the pose engine are built, the cloth is not good enough yet, and the owner said to write it down and move on. What is unresolved and what to try is in [Cloth and the animation](cloth_And_Animation.md).

## The look, as the owner asked

| What | Rule |
| --- | --- |
| Face | Faceless: the head is one smooth egg with **a small tiny nose** and nothing else. No eyes, no mouth, no eyebrows, no ears, no beard (owner, 2026-10-12, said twice because the first heads had ears that read as eyes and a seam that read as a beard). Same family as [the muezzin](../Azan/Adhan/muezzin_Animation.md). |
| Clothes | A white shalwar kameez: a short kameez (it ends a hand above the knee, with long sleeves and side slits) over wide white shalwar trousers, a thin white skullcap, bare feet. **White clothes** for this figure. Other dresses, and several people praying together, are for later (owner: "that is those of the multiple dresses, however for the one now, white clothes"). |
| Sign | A **green crescent** on the left breast of the kameez, drawn larger than a real badge so it reads at the size of the menu. The crescent only, no star (the star motif is overused). |
| Style | Clay-like and calm, the head a little larger than life, the clothes as real cloth (folds from a cloth simulation). |
| Words | The figure carries no text. The posture names in the docs are names of postures, never recitation. |

**Exception to "Icons are Lucide only"** (owner, 2026-10-12): this one picture on the line "Prayer times" is not an icon of the Lucide set. [PRODUCT.md](../../../PRODUCT.md) and [DESIGN.md](../../../DESIGN.md) say so and link here.

## Where it lives

| What | Where |
| --- | --- |
| Blender scripts (tracked) | `Code/Development/Models/Prayer_Figure/`, described in [How it is built](how_It_Is_Built.md) |
| The picture in the app | `shared/src/commonMain/composeResources/drawable/prayer_figure.webp` (a bust, 166 by 192 px, 11 KB); drawn by `feature/menu/PictureMark.kt` and chosen on the line in `MainMenu.kt` (`MenuMark.Picture`) |
| Full size renders, outside git | `../02_Quran_Assets/Images/Renders/Prayer_Figure/` (transparent PNG, 1152 by 1536: the front and the three-quarter view) |
| Drafts and tests, disposable | `Scratch/Design/Figure/` |

## How the picture sits on the menu

The portrait is 34 dp, a rounded square washed with the accent and a fine ring (the same language as the reciters' faces), the bust standing on its lower edge. It is centred on the column of the icons and hangs over its sides, so the names of all lines still start at the same place and the line keeps its height. A bust and not the whole figure, because at the size of a menu icon the whole figure is 15 dp wide and the crescent and the hands are lost; the bust keeps the cap, the nose, the raised hands and the crescent. Pictures for the owner: [to look at](../../Live_Working/Owner_Checks/to_Look_At.md).

## Read next

- [How it is built](how_It_Is_Built.md): the scripts one by one, the commands to make a picture, the measurements, the time it takes, and the Blender facts found on the way.
- [Cloth and the animation](cloth_And_Animation.md): what the cloth taught us, the problem that parked the animation (the kameez rides up when the arms rise), what was not tried yet, and the plan of the Fajr prayer with the poses that exist.
