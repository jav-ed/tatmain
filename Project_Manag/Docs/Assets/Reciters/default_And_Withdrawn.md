# The default reciter and a voice that is not offered

A reader hears **Ahmad Al Nufais** (`mp3quran.259`, `DEFAULT_RECITER_ID` in `core/settings/ReadingSettings.kt`) until they choose another voice (owner, 2026-12-11). `ReadingSettings` stops at once when that id is not in `Reciters.all`.

**Mishary Alafasy is not offered** (owner, since 2026-12-11, final since 2026-12-24): no recitation, no adhan, no picture, and no request is sent. A recording of somebody else that has his recitation in it is not taken up either. His entry still stands in `core/audio/Reciter.kt`, outside `Reciters.all`, because the lists and tests below name it.

- **The marks.** A reciter's mark comes from its place in `Reciters.all`, so taking him out moved every mark by one place. Nobody had a mark in a public release yet.
- **The lists that still name him.** The recitation catalogue of Quran_Resources still holds his block. The hosted list of faces no longer holds his face (2026-12-24). `Reciters.isWithdrawn` names exactly these ids, and the catalogue (`RecitationPacks`) and the faces (`ReciterFaces.parse`) skip only them: any other id that is not in `Reciters.all` still stops the app.
- **A saved choice.** No reader has chosen him (the app is not public), so there is no handling of an old saved choice; a saved `ar.alafasy` stops the app like any unknown id.
- **Tests and pictures.** A test that needs a voice and no list uses the entry `Reciters.Alafasy` as a fixture with a fake engine; the specs of the offscreen pictures name an offered voice (Husary, or Nufais for the credits page).
