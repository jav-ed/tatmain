# Audio player: Reciters

Choosing a reciter, hearing one before deciding, and what the app says about each. Part of [Audio player](linker_Audio_Player.md).

| ID | Feature | What it does | Needs | Level | From |
| --- | --- | --- | --- | --- | --- |
| A4 | Reciter picker | Choose the reciter from the player, from settings or on the first run: one row there opens [the page of the reciters](../../../Design/Navigation/reciters_Page.md), where every voice is a face in a circle and one tap takes it. The style, the size and the downloads are on the page of a voice. What plays carries on from the same ayah, or the same range, page or juz, in the new voice (paused stays paused). | reciter list | Core | Owner |
| A5 | Reciter preview | Hear a short recitation of a reciter before choosing. **Built 2026-10-11:** the whole of Al-Fatiha once, in that voice, from the ring on the reciters page (while it is heard, a tap on another face lets that voice be heard) and from the page of a reciter; a voice that is not on the phone has its few files fetched first (a small, checked download). A voice that is not downloadable and not on the phone has no button. | the files of one surah per reciter | Next | Added |
| A13 | Reciter details | Name, recitation (Hafs, Warsh and so on), style, bitrate, and the source and credit of the audio. The credit is required by the licenses. **Built 2026-10-10**, see Where it stands below. | provider metadata | Core | Added |

## Where it stands (2026-10-08)

| ID | State |
| --- | --- |
| A4 | Built. A reciter whose audio is not on the device is still offered, and the bar then says so. |
| A13 | **Built 2026-10-10:** under the reciter choice (settings, the quick sheet and the first-run page, one `ReciterPicker`) three lines say the recitation and style, the audio quality and the source of the chosen reciter. Only what a source states or what was measured is shown: Raad Al-Kurdi has "Rewayat Hafs A'n Assem - Murattal" (the MP3Quran.net reciters API) and mostly 128 kbps (measured on all 114 files), Alafasy and Husary have 64 kbps (measured) and say that their source (Al Quran Cloud) does not name a recitation or style, because it does not. The owner can tell us by ear what they are, and then the line is filled in. The credits already name the sources. |
| A5 | **Built 2026-10-11**, see the row above. Checked by unit tests (`SamplePlaybackTest`), by flow tests on the real app with our own copy of the files standing in for the network (`RecitersFlowTest`: the voice fetched and then heard, stopped by the same button, the thanks after a surah) and by pictures of the pages in the desktop tool. A real download on the emulator was made on 2026-10-11 (Husary, Al-Fatiha: seven files equal to the catalog, the hearing played, the state kept after a restart). |
