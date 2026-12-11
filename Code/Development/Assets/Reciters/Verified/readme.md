# Verified recordings

The evidence of the complete MP3Quran recordings: one JSON file per recording, with the hashes, sizes and durations of its 114 surahs and the verdict on the published ayah times of each. The build reads these files and `../Catalogue/selection.json` pins each by its hash, so none is edited by hand.

`timing_rejected` of a surah is the reason it plays whole in the app with no ayah shown (never whether it is downloaded). Why, how many and what is open: [Known reciter issues](../../../../../Project_Manag/Docs/Assets/Reciters/known_Issues.md#a-surah-that-plays-whole-with-no-ayah-shown); the count per cause and voice: `uv run ../Catalogue/timing_gaps.py`.
