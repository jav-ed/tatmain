# Add or change a sentence

*Every text a reader sees or a screen reader speaks starts in the English word files. This page says where it goes, how it is named and how the code says it.*

## Where it goes

The subject folders carry the names of the app's features, so `feature/home` has its words in `en/home.json`, the prayer times have theirs in `en/prayer/times.json` and the pages about the app in `en/settings/about/`.

- A sentence goes to the subject that owns it. The file is found by the screen the reader sees it on.
- A word that several subjects use (the name of a page, "Back") goes to `en/shared/`. It is there once, so a page and every door to it say the same.
- A subject starts as one file. When it passes about 150 sentences, or two clear parts show, it becomes a folder with a file per part. A folder with more than about nine files is grouped the same way, by the folders of the feature.

Errors that only a developer sees (`error("...")`, `require`) stay in the code, in English.

## How it is written

```json
{
  "// slideFor": "A note for the translator. It never reaches the app.",
  "slideFor": "Slide {way} for {content}",
  "slides": {"zero": "no slides", "one": "{count} slide", "other": "{count} slides"}
}
```

- **Key:** camelCase, named for what the sentence is for, not for its words ("placeNeeded", not "chooseAPlace"). The key stays when the wording changes.
- **Names in braces** stand for what the app fills in. Never build a sentence out of pieces in the code: another language orders them differently. Write one sentence per case instead.
- **Counted sentences** have a form for "one" and "other", and may have "zero" for a sentence of its own.
- **A note** (`// key`) is worth writing when the English alone could be understood in two ways: where it stands, what a word refers to, how much room there is.

Our [voice](../../Brand/voice.md) applies to the English sentence first.

## How the code says it

The build writes one object per file. Its name is the path: `home.json` becomes `HomeText`, `shared/pages.json` becomes `SharedPagesText`.

```kotlin
HomeText.changeBackground
HomeText.slideFor(way, content)
HomeText.slides(count)
```

Read the sentence where it is shown. Do not keep it in a `const`, in the constructor of an enum or in a `remember` without a key: it would stay in the old language when the reader changes it. An enum gets `val label: String get() = when (this) { ... }`, or takes its words as a function: `Off({ SettingsText.off })` with `private val labelWords: () -> String`.

A name the code compares or saves (`"Horizon" ->`, `== "Rainfall"`, a route, a file value) is never a word, even when the reader sees the same word elsewhere: translated, it would lose what the reader saved.

## When English changes

- **Only the wording, same meaning:** change the English file. Look at the translations and leave them if they still say the same.
- **The meaning changes:** give the sentence a new key and delete the old one in every language. The languages then show English until they are translated, never an old meaning. The build stops on a key that English no longer has, so none is forgotten.
