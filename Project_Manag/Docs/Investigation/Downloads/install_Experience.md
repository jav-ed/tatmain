# Downloads: the install flow, the animation, the Bismillah banner, the thanks and the licence

*The owner (2026-10-10): a very high polish feeling through animation; a lively flow that says what is happening and ends with "alhamdulillah, it is installed"; a thanks and a du'a for the provider; the licence shown; a loading banner always carries the Bismillah; everything reusable.*

## Where the flow happens

| # | Shape | Verdict |
| --- | --- | --- |
| 1 | A full page per install | Drop: the reader loses the place they came from |
| 2 | **A sheet over the current screen with the scene, for one pack the reader asked for** | **Chosen**: the reader stays where they are, the moment gets the scene |
| 3 | Rows with a small ring inside the manager, for many packs at once | **Chosen as well**: bulk work stays calm, the big scene would be silly for 40 surahs |
| 4 | A system notification only | Drop: the app is open, and the notification adds a permission |

## The steps, said in the natural voice

The words follow [natural voice](../../Brand/natural_Voice.md): the natural words sit inside the sentence, a future carries inshallah, a closing or failure never cheers, errors wish ease by Ar-Rahman, instructions stay plain.

| Moment | On screen |
| --- | --- |
| Ask | "Get Saheeh International (English)?" and under it "0.9 MB from tanzil.net, translated by Saheeh International." and the licence line (below). Buttons: Get, Not now. |
| Begin | the Bismillah, once, as the scene opens (an owner rule: a loading banner carries it) |
| Fetching | "Downloading from tanzil.net" and "0.4 of 0.9 MB" |
| Checking | "Checking that every byte is exactly as Tanzil published it" |
| Processing (only kinds that need it) | "Getting it ready", with the step in words |
| Placing | "Putting it in place" |
| Done | "Alhamdulillah, it is installed." Then the thanks (below), then the buttons "Use it" and "Done" |
| Waiting a while (only when more than about 20 seconds are left) | "This takes a few minutes inshallah. You can leave this page, it goes on." |
| No connection | "No connection, so nothing was changed. May Ar-Rahman make it easy for you. Try again when you are online." |
| The provider's file differs | "This file did not match the verified copy from Tanzil, so the app cannot use it. Try again later." It never promises a newer app ([what happens when a provider changes a file](catalog_And_Verification.md)). A text we hold only by its size has no verified copy to differ from, so it says instead: "The files from Tanzil could not be used, so nothing was added and the app is as it was. May Ar-Rahman make it easy for you. Try again later." ([the loader](../../First_Run/loader.md#a-stop)). |
| No room | "There is not enough room on the phone: 12 MB are needed. Nothing was started. May Ar-Rahman make it easy for you." |

One reaction per moment, so only "Done" says alhamdulillah, and the thanks is a separate moment of its own.

## The thanks and the du'a

The owner's wording (2026-10-10): thank the provider, make a du'a for them with Ar-Rahman, be honest about where the data comes from. The sentence, one function over the provider list so the flow and the credits page can never differ:

> JazakAllahu khairan, Tanzil. May Ar-Rahman accept from them and reward them in this life and the next.

"Them" because a provider is a team, a project or a family. For audio the line names the host and the reciter: "JazakAllahu khairan, Islamic Network and Mishary Alafasy." The honest line sits above it: "These files come from tanzil.net, the translation is by Saheeh International." The natural-voice page gets a note that this is a use of Ar-Rahman outside the ease du'a, by the owner's word.

## The licence

Option A: a gate ("I agree") before every download. Option B: **show it plainly, no gate.** The reader fetches a public file the provider offers, the terms ask for credit, verbatim use and a link, and the app keeps all three. A gate only adds a tap and a legal claim we cannot judge. Chosen: B.

What B shows: in the ask step one short line in our words, "Free to read, not for sale. Credit: Tanzil. The text is never changed." with a "Terms" control that opens the longer text (`ExplainedText`, hidden by default). On the done card and on the credits page the same licence by its id. Where the licence is not free (a source with no stated terms, like MP3Quran.net) the pack is not offered at all.

| Licence id | Short | Long (from the provider's own terms, checked 2026-10-10) |
| --- | --- | --- |
| tanzil-text | Free to use with credit, never changed | Creative Commons Attribution 3.0. Verbatim copies may be copied and distributed, changing the text is not allowed, the source (Tanzil Project) is named and linked to tanzil.net, the copyright notice stays in the copy. |
| tanzil-translation | Free for non-commercial use, credit the translator | Provided for non-commercial purposes only; otherwise permission from the translator or publisher; a link to Tanzil's translations page when more than three are used. Each translation also has its own rights-holder. |
| islamic-network-audio | Free to listen to, not for sale | Recitations licensed to Islamic Network by the reciters for free, non-commercial redistribution. Streaming and downloading are fine for personal and educational use. The copyright stays with the reciters, who may ask for removal. |

## The animation

The verdict of [Animation](../Ui_Assets/animation.md) stands: Compose's own APIs, nothing added (Lottie, Rive, dotLottie dropped). What is built from them:

| Piece | Movement | Reduced motion |
| --- | --- | --- |
| **ProgressRosette** (the scene) | the six-petal rosette (since 2026-10-12, before that the eight-pointed star of our icon) draws its outline along the path as the bytes arrive (`PathMeasure` segment); while checking it turns slowly; placing makes it pulse once; done fills it with the accent, sends two soft rings outward and draws a fine keyline once round inside its edge (2026-12-02); failed dims it and lets it settle, no red | no loops: the outline jumps to the new length, the fill and the keyline appear, no rings |
| **The row of a pack** | the line of words and the action word fade into each other, the thin progress line follows the bytes; a pack that is here ends its row with a tick (the mark of the plan, `StateMark`, is gone since N11, 2026-10-22: a row has nothing in front of its name) | swap |
| **Rows** | a row that changes section slides there (`animateItem`), long text opens with `AnimatedVisibility`, sizes and counts count up | swap |
| **Steps list** | each step fades in under the one before, a finished step gets its check drawn | swap |
| **LoadingBanner** | see below | static |

Rules: one rhythm (the two lengths in `Motion.kt`), springs for things the reader moves and eases for things that happen, nothing loops longer than the work, every movement asks `LocalSystemReducesMotion`, and the frames are measured on the owner's phone with the other motion (Q13). A gallery page in the offscreen driver draws every state so the look can be judged without a device, and a test steps the animation clock by hand.

## The Bismillah in every loading banner

The owner: whenever there is a loading banner it carries the Bismillah. So loading is one component, `LoadingBanner(message, progress?)`, and nothing else in the app shows a spinner or a bare "Loading".

| # | Option for the Arabic | Verdict |
| --- | --- | --- |
| 1 | Our own Latin word "Bismillah" everywhere | where the Quran is not loaded yet (the first splash), because the text and its font are not there; it is our word, not Quran text |
| 2 | **The Arabic of ayah 1:1 as imported, by a composition local that the app sets when the Quran is loaded, with the Latin word under it** | **everywhere after the first splash**; it is the Quran text shown as imported, never retyped |
| 3 | The Arabic cut at build time into a tiny file | later if the first splash should show Arabic too: one resource the build cuts byte for byte from the verified text |

The banner: the Bismillah, a soft gold light that slides across it once every few seconds (a gradient mask, no loop faster than the work), the message under it in our words, and the progress when there is one (the thin star line). Reduced motion: the text and a still line. It replaces the splash text, "Looking in the translation…", and every waiting moment that follows (backup restore, the text check, a share card). The natural-voice page says the Bismillah belongs to every loading banner by the owner's word.
