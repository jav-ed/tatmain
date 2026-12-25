# Brand: Natural Voice

This file owns the Muslim words and when they are said: the way a Muslim speaks to another Muslim. The whole voice (who speaks, the qualities, what we never claim) is in [voice](voice.md). The natural words live inside the sentence, the way they do in a family or between friends, and they are not a decoration added afterwards or a translation of something a Muslim would never say. It covers the words, when they are said, and the rules for writing a message. It governs our own words only: the Quran itself and its translations are never touched by this voice, see [Quran text boundary](../Decisions/quran_Text_Boundary.md).

The voice was carried over on 2026-10-08 from the Intake App project (`Project_Manag/Docs/Descr/Natural_Voice/natural_Voice.md` in that repo) so that both projects speak with one voice. General sentences are kept in the original wording. Parts that belong only to the matching service are left out and listed at the end.

## The idea

When someone shares good news, Muslims do not say "Congratulations, that is good." They say Mashallah, twice when the news is very happy, and then what the news deserves: Subhanallah for wonder, Alhamdulillah for gratitude, a du'a for the future. They say inshallah when they speak about tomorrow, alhamdulillah when something has been completed, and they wish each other ease with a short du'a. None of this is added afterwards. It is how the sentence is built. The app is a Muslim app first, so it speaks the same way, in every language we write.

**How we name it.** These are natural words and this is the natural voice, never "religious phrases", "faith words" or "Islamic wording". In Islam the religion is the whole way of life, not a separate area of it that gets a label, so a Muslim does not hear Mashallah or inshallah as religious speech. It is just how they talk. A name with a religious tone makes the next agent treat the words as decoration to add or to leave out, and the voice stops sounding like us.

The Arabic words stay Arabic in every interface language, in Latin letters. In Urdu they stand in Urdu script (owner, 2026-12-26, [Urdu](../Languages/Per_Language/urdu.md#the-muslim-words)). The rest of the sentence is in the reader's language and follows that language's own rules (French `vous`, German `du`, and so on).

## The words and when they are said

| Word | When a Muslim says it | How we use it |
| --- | --- | --- |
| *Inshallah* | About anything ahead: a plan, a promise, a hope, or hope that something will not happen | Every promise or outcome that is not ours to guarantee. It sits inside the sentence next to the verb, with no commas around it, and it never appears as an afterthought at the end (the `inshallah` skill). Example: "Our team will inshallah contact you." |
| *Mashallah* | Admiring something good that has happened, someone's effort, or good news | Good news about the reader or their effort. Once, or twice for the happiest news, never more: a person does not stutter it. |
| *Subhanallah* | Wonder at something beautiful or astonishing | Wonder at news that is astonishing. |
| *Alhamdulillah* | Gratitude to Allah for a good that has come or been completed | When something we did on the reader's behalf succeeded. |
| *Baraka* | Wishing a good beginning to grow and last: "may Allah put baraka in it" | The biggest celebration. We say baraka, never "bless". |
| *Allahu akbar* | Great joy and awe | Held back: Alhamdulillah already carries the gratitude of the biggest news. |
| *Ar-Rahman* | Asking the Most Merciful where mercy is what the person needs | Inside the ease du'a for a disappointment. It stays Arabic in every language and keeps its capital inside the sentence. **Also the thanks for a provider (owner, 2026-10-10):** after something is downloaded from an **Islamic institution** the app says "JazakAllahu khairan, <provider>. May Ar-Rahman accept from them and reward them in this life and the next." ("them", because a provider is a team or a family, never a guess about one person). **Anyone who is not an Islamic institution, such as GitHub or Google, gets only "Thank you, <name>." with no du'a (owner, 2026-10-11, very important).** One function says it (`thanksWords`), shown in the install flow and on the credits page. The rule and who is who: [Thanks and du'a](thanks_And_Dua.md). |
| A short du'a: "May Allah make it easy for you", "May Ar-Rahman make it easy for you", "May Allah guide you to what is best for you", "May Allah put goodness in it", "May Allah put baraka in it" | Wishing ease or goodness in front of a task, a waiting time, a disappointment or a good beginning | Ease by Allah for a warning or a request for changes, ease by Ar-Rahman where the reader is disappointed and needs mercy, guidance for a decision with a deadline, goodness or baraka for a good beginning. A du'a asks Allah, it never promises an outcome, which is why it is not "inshallah Allah will". |
| *Bismillah* | Beginning something important | Where a screen opens something that matters. Not in routine messages. **Every loading banner carries it (owner, 2026-10-10)**, because a wait is a beginning too: one reusable `LoadingBanner` shows it, so no loading message is written without it. |

All the words in the table are said to every reader: they speak for us about our own gratitude and trust, and claim nothing about the reader.

*Assalamu alaikum* and *JazakAllahu khairan* are also part of the natural voice. Each has one spelling in Latin script, exactly as written here. In the Intake App only a recorded answer of non-Muslim changes them to a plain greeting and a plain thank you, and unknown means Muslim. This app records no religion, so both phrases are used as they are.

## Rules for writing a message

1. **Inside the sentence.** Say inshallah where the sentence speaks of the future, and place it by the language's own rule (the `inshallah` skill has one guide per language). Do not append a phrase to a finished sentence.
2. **One reaction per moment, Mashallah at most twice.** A message gets the words its moment calls for, once. Do not put a phrase on every line, and never stack words in front of the news like a slogan.
3. **Good news cheers, closing never does.** A message that closes something, or reports a No, a missed deadline or an error, never says Mashallah or any cheer. It states the fact plainly, thanks for the trust and wishes ease by Ar-Rahman.
4. **Instructions stay plain.** Sign-in links, passwords, payments, legal text and deadlines are precise and short. The natural words belong around them (the greeting, a du'a at the end), never inside the instruction.
5. **Every language the same.** If a message carries a phrase in English it carries it in all the languages we ship.
6. **Inshallah follows the skill.** It is how we speak, not an afterthought: inside the sentence next to its verb, no commas, placed by the language's guide in the `inshallah` skill.
7. **Whenever we say "will", it comes with inshallah, and it reaches (owner, 2026-10-07).** Where it goes, how a negative takes it and how each language places it is the `inshallah` skill; it is not repeated here. What is ours: a negative "will" is not rewritten into the present to avoid it; inshallah is not forced into every sentence, because once a message, sheet or paragraph has said it the sentences that follow are covered unless they are too far away ("here and there"); and a fact that happens now needs no "will" and is said in the present tense, money always so, with no inshallah on a price, a reservation or a charge.

8. **Words about the Quran honor Ar-Rahman (owner, 2026-11-02).** They stand at the highest place and the rule has its own page: [honoring the words of Ar-Rahman](honoring_The_Quran.md).

## Left out of this copy

These parts of the original belong to the Intake App's matching service and are not carried over. They stay in that repo; open them there if a similar need appears here.

- The four confetti celebrations of the matching flow and the table of their titles and emails.
- Message coverage: the map of which candidate emails and notices already speak this way.
- Rules about code: the shared `words.ts` and `dua.ts` catalogs, the spelling and repetition tests, the email renderer that opens every mail with the Bismillah, and Roman Urdu in messages. How words are stored in this app (Compose Multiplatform string resources) will inshallah be decided when the first interface text exists.
- The religion-dependent greeting and thanks implementation, which needs a recorded religion.
