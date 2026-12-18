# Recitation sources: whose audio, whose times

**The rule (owner, 2026-12-01): the audio comes from MP3Quran, the times from QUD.** We assume that QUD's times are better than MP3Quran's own, so they are preferred wherever QUD has the same recording. Where QUD names a recording at another site, the first question is whether MP3Quran has the same one: then that other site is not needed. Another site is taken up only for a reciter or a recording that MP3Quran does not have.

**The answer for our 91 voices with one file for each surah (2026-12-01):**

| | Voices | Surahs without times today |
| --- | ---: | ---: |
| QUD names exactly the MP3Quran files that we play | 69 | 1,731 |
| QUD names another site, **but it is the same recording** as MP3Quran's | 11 | 710 |
| QUD has the same recitation at another speed, its times do not fit | 4 | 233 |
| QUD has another recording of the reciter | 6 | 83 |
| QUD has nothing (Hafs) | 1 | 4 |
| Together | 91 | 2,761 |

So **MP3Quran's audio with QUD's times can work for 75 voices**: the 69, and six of the 11 (Alsouasi, Alalaqmi, Nauina, Basfer, Noah Ahmad, Al-Yamani). For two more it works in some surahs (Kamel 21, Al-Dosari from 79 on); Soufi keeps MP3Quran's times because the long surahs drift. Abdulbasit and Ahmed Amer open differently at MP3Quran and keep MP3Quran's own times. **Built (2026-12-01): 77 voices take QUD's times in 8,544 surahs, and 2,191 of the 2,761 gaps get times; 133 surahs of these voices stay without** (`select_voices.py`, which prints the reasons). The app's own reader accepts all 8,544. Only nine ayat have been heard so far (eight right, the wrong one is Soufi's). [How the app does it](../../Decisions/qud_Times.md).

- [The same recording or not](same_Recording.md): how it was found out without downloading audio, the result for each of the 22 voices, why QUD took another file, and what is still to be checked. Read it before using QUD's times on a file that QUD does not name.
- [Without the Islamic Network](without_Islamic_Network.md): whether the eight voices with one file for each ayah, and EveryAyah's four ayat, are needed, with MP3Quran's set and the times for each. Read it before replacing a voice of the Islamic Network.
- [Limitations](limitations.md): everything that stands in the way, in one list: the voices that stay without QUD's times, what each site forbids, faults in recordings, conditions of QUD. Read it before promising a voice or a feature.

What else belongs to it: which ways to times there are and their order ([ways to ayah times](../Audio_Timing/ways_To_Times.md)); QUD, its data and how to get its lists again (Quran_Resources, `Project_Manag/Docs/External/Providers/Recitations/qud_Technologies.md`); what each site allows and whom we asked (Quran_Resources, `Project_Manag/Docs/External/Permissions/Recitation_Access/linker_Recitation_Access.md`). The scripts: `Code/Development/Assets/Reciters/Qud/`.
