# First run: the loader

*What the reader sees while Arabic (Quran) is downloaded after install: one bar at the foot of the page, three steps, the words, a stop with the one thing to do, and what the pages that need the text say meanwhile. Part of [the first-run change](linker_First_Run.md); the pack it follows is described in [the reading pack](reading_Pack.md). Every sentence here is about the words of Ar-Rahman, so it follows [honoring the words of Ar-Rahman](../Brand/honoring_The_Quran.md): the label is "Arabic (Quran)" (`READING_NAME`), never a figure of speech.*

## What it is

One value, `ReadingLoad` (`core/download/ReadingLoad.kt`), says where the first install of Arabic (Quran) stands: `Quiet` (nothing to show), `Working` (a step, how far it is, the bytes), `Stopped` (why, and one action) or `Done`. It is made from the state of the pack in the download center (`readingLoadOf`, one table, tested) by `ReadingTextInstall`, which also reads the text into memory as the last step. The app holds it as a `StateFlow` (`AppViewModel.readingLoader`); only the pieces that show it recompose while the bytes arrive.

## The three steps

The owner named them: downloaded, final checks, inclusion. They are the three stages of the installer, so the loader shows what happens and never waits for show: on a fast line all three pass in a second.

| Step | The installer is | The bar says | Shown with |
| --- | --- | --- | --- |
| Downloaded | fetching (or queued, or starting) | "Downloading Arabic (Quran)" | the bytes that arrived, "1.1 of 2.2 MB"; the line of the step fills with them |
| Final checks | checking the files and the shape of the text (`QuranTextCheck`) | "Checking the download" | the line of the step breathes, there is nothing to count |
| Inclusion | placing the files and reading the text into the app | "Adding Arabic (Quran) to the app" | the same |

The three lines stand side by side under the words, each with its name under it; a finished step carries a tick, the one that runs stands in the color of the text, the ones to come are quiet. When all three are finished the bar says "Alhamdulillah, Arabic (Quran) is ready to read." for two and a half seconds and leaves. The size of the files is a guess ([the size is a hint](reading_Pack.md#the-size-is-a-hint)), so the line of the first step never runs past its end.

When the three names do not fit side by side, on a narrow screen or with the reader's large text (`stepsFitInARow`: a third of the card must hold "Downloaded" and its tick, which takes about 88 dp at the normal size, so the rule asks for 100 dp times the text scale), the steps stand one under the other, each name beside its own line, and the header gives the Bismillah and the bytes one line and the words the next. A name is never cut inside a word.

## A stop

A stop says why in plain words and holds one action. Nothing cheers, nothing is red. The words are those of the download flow (`DownloadFailure.words`), so every place that says why a download stopped says it the same way.

| The center says | The bar says | The action |
| --- | --- | --- |
| Failed: no connection, no answer in time, no room, an answer that is not a file | the fact, what is still true, a du'a for ease by Ar-Rahman | Try again |
| Failed: the text arrived in a shape the app cannot use | "The files from Tanzil could not be used, so nothing was added and the app is as it was. May Ar-Rahman make it easy for you. Try again later." (a text we hold only by its size has no verified copy to differ from, so the words of a verified file do not fit) | Try again |
| Waiting for Wi-Fi (the reader turned "Wi-Fi only" on) | "Waiting for Wi-Fi to download Arabic (Quran). It begins when you are connected, or turn Wi-Fi only off in Downloads." | Open Downloads |
| Paused | "The download of Arabic (Quran) is paused." | Continue |
| Not yet (stopped and not asked for any more) | "Arabic (Quran) has not been downloaded yet." | Try again |

"Try again" and "Continue" ask the center for the pack again; the next start asks again anyway.

## Where it shows

- **The bar** stands in the shell of the app, above the player bar and under every page, so no screen needs to know about it. It is one calm rounded card of the same family as the player card. It keeps away from the welcome page, which says nothing of the install: the install has started, and the reader reaches the bar the moment the page is left.
- **The pages that need the text** (the reader, the facts page, the search, the dua passages and the rest of [the model split](model_Split.md)) keep their title and their way back and show the banner of the app with "Preparing Arabic (Quran)", or "Arabic (Quran) is not ready yet" when the install has stopped. They open by themselves when the text arrives.
- **Downloads** keeps the pack when everything is removed and names it among what is kept because the app reads it. It has no list of its own among the kinds.

## Tests

`ReadingLoadTest` fixes the table from state to loader, and `ReadingLoaderFlowTest` starts the real app without the text, behind a server in memory that the test holds back or makes fail. The offscreen driver shows the bar in every moment (`text: none`, `loader: all`, see [desktop setup](../Setup/desktop_Setup.md)); look at it light and dark, at 320, 375 and 412 dp and with `fontScale: 1.5`.

## Options weighed and dropped

| Option | Dropped because |
| --- | --- |
| A bar on every page, drawn by each page | Thirty places to change and to forget; the shell owns the space under the page. |
| The state inside `QuranTextState` | Every tick of the bytes would redraw every screen that reads the text. The loader has its own flow. |
| A fake delay so the steps can be seen | Dishonest; the loader shows only what happens. |
| A spinner | The app has one way to show that it waits (the Bismillah and a line); nothing else spins. |
| The full-size banner as the bar | A fifth of the screen for a few seconds; the bar is the same words in a quarter of the height. |
