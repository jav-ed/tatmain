# Recitation audio issues

Faults in the sound of the recordings we play, as against faults in their times or sources (those are in [Recitation sources](../Recitation_Sources/linker_Recitation_Sources.md)). Each page says how the fault is found in the sound, what was found on which voice, and what the method cannot see. The scripts live in `Code/Development/Assets/Reciters/Audio_Issues/`.

What we learned about changing the sound itself (2026-12-07): an AI noise remover made for speech fades every held sound (madd, ghunnah) while the reciter still holds it, so no such processing touches a recitation. Evidence in the audio enhancement repository, `Project_Manag/Docs/Investigation/Noise_Model/recitation_Test.md`. What may help without changing a file is a fixed volume per voice, applied by the player.

## Pages

- [Inserted openings](inserted_Openings.md): an A'udhu Billah or Bismillah recorded apart and joined in front of the surah, louder or darker than what follows. How `opening_check.py` finds it (digital silence at the join, a jump in loudness or tone across it), the result on Ahmad Al Nufais (18 of 114 surahs with a join, 16 of them one 9-second opening), what it cannot see, and its link to the lead-in rows of ten voices. Read it before checking another voice or deciding what the player does with such an opening.
