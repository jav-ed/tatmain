# Prayer figure: the faceless man in white who prays

Everything about the 3D figure of a man praying lives in this folder (owner, 2026-10-12). It began as a wish for the line "Prayer times" on the main menu: a figure who makes takbeer with the hands at the ears. The owner then asked for realistic clothes, a white shalwar kameez with a green crescent, and later for the two fard rak'ahs of Fajr as an animation. The figure is made in Blender with our own scripts, so every picture of it can be made again.

**Portrait, 2026-12-15.** The still in takbeer has its own fitted sleeves, cuffs and collar, with the original rig, head and hands. The owner chose this portrait for the Prayer times row in [All features](../Design/Navigation/linker_Navigation.md). An editable Blender scene and transparent render can be generated with [the portrait recipe](how_It_Is_Built.md#make-the-portrait).

**Animation remains parked.** The full-body model has a separate cloth solver. The fitted portrait is specific to one pose and does not resolve the problems in [Cloth and the animation](cloth_And_Animation.md).

## The look, as the owner asked

| What | Rule |
| --- | --- |
| Face | Faceless: the head is one smooth egg with **a small tiny nose** and nothing else. No eyes, no mouth, no eyebrows, no ears, no beard (owner, 2026-10-12, said twice because the first heads had ears that read as eyes and a seam that read as a beard). Same family as [the muezzin](../Azan/Adhan/muezzin_Animation.md). |
| Clothes | A white shalwar kameez: a short kameez (it ends a hand above the knee, with long sleeves and side slits) over wide white shalwar trousers, a thin white skullcap, bare feet. **White clothes** for this figure. Other dresses, and several people praying together, are for later (owner: "that is those of the multiple dresses, however for the one now, white clothes"). |
| Sign | A **green crescent** on the left breast of the kameez, drawn larger than a real badge so it reads at the size of the menu. The crescent only, no star (the star motif is overused). |
| Style | Clay-like and calm, the head a little larger than life, the clothes as real cloth (folds from a cloth simulation). |
| Words | The figure carries no text. The posture names in the docs are names of postures, never recitation. |

The menu uses the static portrait exported by [the portrait recipe](how_It_Is_Built.md#make-the-portrait). Keep the space around the cap and both hands. The lower edge of the shirt rests on the bottom of the tinted frame. `MenuLineRow` reserves the width of `PictureMark` for every row so the labels line up. The title already names the action for a screen reader.

## Where it lives

| What | Where |
| --- | --- |
| Blender scripts (tracked) | `Code/Development/Models/Prayer_Figure/`, described in [How it is built](how_It_Is_Built.md) |
| Menu asset | `shared/src/commonMain/composeResources/drawable/prayer_figure.webp` is the only portrait shipped. Use the same asset for both ways into the menu. |
| Editable still | `portrait.py` writes `portrait.blend` and `portrait.png` together in a fresh output directory outside the app resources. |
| Full size renders, outside git | `../02_Quran_Assets/Images/Renders/Prayer_Figure/` (transparent PNG, 1152 by 1536: the front and the three-quarter view) |
| Drafts and tests, disposable | `Scratch/Design/Figure/` |

## Read next

- [How it is built](how_It_Is_Built.md): the scripts one by one, the commands to make a picture, the measurements, the time it takes, and the Blender facts found on the way.
- [Cloth and the animation](cloth_And_Animation.md): what the cloth taught us, the problem that parked the animation (the kameez rides up when the arms rise), what was not tried yet, and the plan of the Fajr prayer with the poses that exist.
