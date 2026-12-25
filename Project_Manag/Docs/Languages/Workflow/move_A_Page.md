# Move the texts of a page

*The texts of most pages are still in the Kotlin code and show in English in every language. This page says how to take a subject over into the word files. When none is left, this page goes.*

1. **Choose the subject.** `uv run Code/Development/Languages/still_in_code.py` counts what is left per subject, and with a name (`prayer`) it prints the lines. It guesses, so look at the screens too.
2. **Look for a word that exists.** The names in `en/shared/pages.json` are used, not written again.
3. **Move the English unchanged** into `en/`, as in [add a sentence](add_A_Sentence.md). Copy it, do not type it again: many screen tests find their way by the English words.
4. **Join what was built from pieces** into whole sentences: a sentence with "on" or "off" put into it becomes one sentence per case.
5. **Free the words that are read only once:** a `const`, the constructor of an enum, a `remember` or a `by lazy` keeps the old language. Turn it into a getter.
6. **Translate** it in the same change, or leave it to the report of missing sentences.

Some lines the script shows never move: names of places, reciters and works, credits and licences, and everything that is the Quran, a translation of it or a dua.
