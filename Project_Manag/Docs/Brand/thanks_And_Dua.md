# Brand: Thanks and du'a

This file owns how the app thanks the ones whose work it carries, and **who gets a du'a**. The rule is the owner's (2026-10-11, marked very important, widened 2026-12-03): **the du'a is made for everyone who does Islamic work and names themselves Muslim. Never for GitHub, Google, a hosting platform or any other organisation that is not one.** Those get a plain thank you. Everything below follows from that one line.

**The reader is a Muslim, so the reader is never told "thank you" (owner, 2026-11-02).** The audience of the app is assumed to be Muslim. When the app thanks the reader for something (waiting, a message, a choice) it says "JazakAllahu khairan" and what it thanks for. "Thank you" is for a party known not to be Muslim: formal and plain. That is the case of the rules below for GitHub, Google and every organisation that is not an Islamic institution. The du'a of rule 1 is a longer thing and stays for Islamic work by Muslims. A person we credit, whose faith we do not know (a font designer, a photographer), stays on the plain thank you of rule 3: the app does not guess about one person.

## The rule

1. **A du'a for everyone who does Islamic work and names themselves Muslim** (owner, 2026-12-03: "Everybody who is doing Islamic work and is identifying himself as a Muslim, we are making dua for him"): a Quran complex, a Quran project run by Muslims, an Islamic network of the Quran, a team that times recitations for the Quran. The words: "JazakAllahu khairan, X. May Ar-Rahman accept from them and reward them in this life and the next."
2. **Everyone else gets a plain thank you**: "Thank you, X." No JazakAllahu khairan, no du'a, no Ar-Rahman. This covers code hosts (GitHub), companies (Google, Tarteel as a company), and anyone whose standing we do not know.
3. **"Them", never "him" or "her".** An institution is a team, and the app does not guess about one person. A person (a font designer, a reciter) is thanked plainly unless the owner says otherwise, because the app does not know a person's faith or standing.
4. **One function says it, one flag decides it.** `thanksWords(names, islamicInstitution)` in `core/download/model/DataProvider.kt` is the only place the words exist. The flag is `DataProvider.islamicInstitution`, and it has **no default on purpose**: whoever adds a provider has to answer it. A pack's thanks (`DownloadPack.thanks()`) follows the flag of the pack's provider, so a pack from a provider that is not an Islamic institution can never carry a du'a, even if the pack names a reciter too. When a second provider gave a few files of the pack (`alsoFrom`), it is thanked by the same rule after the first; when both are Islamic institutions they are named in one thanks with one du'a, because the same words twice in a row read like a stutter.
5. **Where it shows:** after a download in the install sheet, and on the credits page under the source (the [look of it](../Thanks/target_Spec.md): the thanks leads each block, in the size of the text). Both call the same function, so they cannot say different things. The thanks page says the du'a once for all its givers, who are Islamic institutions; the line to everyone on "Sources and licences" is a plain "Thank you", because it also reaches people and companies.
6. **Quranic things are credited and thanked, plain Latin fonts are not** (owner, 2026-10-11). The Quran text, the translations, the recitations, the Arabic fonts and the Indo-Pak fonts get a place on the credits page with the source address and a thank you. Latin fonts for the interface get none on that page, their notices are kept in the licence files instead (see Fonts (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Fonts/quranic_Register.md`)).
7. **A credit says where we get it from, nothing more** (owner, 2026-12-02): no sentence on whose a recording is or what permission a source holds ("each recording belongs to its reciter"). We are not the ones who decide that.

## Who is an Islamic institution today

The flag is set in `DataProvider`. Two kinds of entry: what the code already carries, and what is written down for later so nobody has to decide it twice.

| Who | In code | Du'a | Why / state |
| --- | --- | --- | --- |
| King Fahd Glorious Quran Printing Complex | not a provider yet; its font is thanked on the credits page with `thanksWords(..., islamicInstitution = true)` in `BuiltWithCredits.kt` (since 2026-10-11, the owner confirms) | Yes | A Quran printing institution of the Muslim world. When its font or text becomes a download, it is added with `islamicInstitution = true`. |
| Tanzil | `DataProvider.Tanzil`, true | Yes | A Quran project, built as the owner's first decision. Settled by the widened rule (2026-12-03). |
| Islamic Network (alquran.cloud) | `DataProvider.IslamicNetwork`, true | Yes | A network for the Quran and Islamic learning. Settled by the widened rule (2026-12-03). |
| MP3Quran.net | `DataProvider.MP3Quran`, true | Yes | A site of recitations. Settled by the widened rule (2026-12-03). |
| AlAdhan (aladhan.com), adhan recordings | `DataProvider.AlAdhan`, true (2026-12-02) | Yes | The prayer times site of the Islamic Network, so the same institution. The muezzin is thanked beside it, as a reciter is. |
| IslamHouse (islamhouse.com) | `DataProvider.IslamHouse`, true (2026-12-22) | Yes | Shares the Quran's meanings and Islamic knowledge in many languages; the reading of the German translation comes from it. By the widened rule. |
| QuranEnc.com (quranenc.com) | `DataProvider.QuranEnc`, true (2026-12-23) | Yes | Publishes translations of the Quran with explanations in many languages, made by the Rowwad Translation Center and others; the English a new reader sees first comes from it. By the widened rule. |
| Google Fonts, optional Latin faces | `DataProvider.GoogleFonts`, false; `creditInApp = false` (2026-10-25) | **No** | The owner's plain-Latin-font exception: no app thanks/credits entry, including after download. Each family includes its original OFL notice and copyright internally. Delivery is our own service only; the font UI has no source/licence explanation. This does not change the Noto Quranic-font credit. |
| Presidency of Religious Affairs at the Two Holy Mosques | `DataProvider.TwoHolyMosques`, true (2026-12-02) | Yes | The presidency of the Haram and the Prophet's Mosque; several faces of its imams are taken from its roster and its X account. Listed in the credits only while such a face is. **The owner confirms.** |
| The faces of the reciters from our server | `DataProvider.ReciterFaces`, false; `creditInApp = false` (2026-12-02) | **No** | Our own server only delivers them. Each face thanks who published it: the Presidency above with the du'a, a reciter's own account and the Bayaan app plainly (a person, an app project). |
| Wikimedia Commons, adhan recordings | `DataProvider.Commons`, false (2026-10-26) | **No** | A publishing platform, not an Islamic institution. The recording's credited author and Commons receive plain thanks; the source, unchanged-use statement and recording-specific licence stay in the central credits inventory. |
| QUL / Tarteel | not a provider | Not decided | A company that publishes the resources. The owner decides before anything of it is offered. If it is thanked as a company, it is a plain thank you. |
| DigitalKhatt | not a provider | Not decided | Open source project, its font is OFL. A plain thank you until the owner says otherwise. |
| QuranWBW.com | thanked on the credits page through `CreditProviders.kt`, true (2026-11-30) | Yes | A Quran project (owner, 2026-11-30). Its permission came on 2026-11-29. |
| QUD Technologies | thanked on the credits page through `CreditProviders.kt`, true (2026-12-03) | Yes | Gives the times of recitations; Islamic work by Muslims (owner, 2026-12-03). |
| GitHub, Google (Google Fonts, Noto), Greentech Apps | not a provider | **No** | Platforms and companies. A plain thank you where we thank them at all. |
| Khaled Hosny (Amiri), the Noto authors, the authors of Lucide | not a provider | **No** | People and open source projects: plain thank you, the app does not guess about a person. |

## A pack with a person in it

A recitation is by a reciter, a person, and comes from the Islamic Network, an Islamic institution. The pack thanks both, "JazakAllahu khairan, Islamic Network and Mishary Alafasy. May Ar-Rahman accept from them and reward them in this life and the next." The du'a follows the provider of the pack (rule 4), so a recitation that came from a provider that is not an Islamic institution would be thanked plainly, the reciter included. A picture of a reciter from Wikimedia Commons is thanked through its photographer, a person on a platform: a plain thank you (Reciter pictures (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Reciter_Pictures/linker_Reciter_Pictures.md`)).

## How to add a provider

1. Add the entry in `DataProvider` and **answer `islamicInstitution`** (the compiler asks for it).
2. An Islamic institution also gets its few words in `core/credits/tree/Givers.kt`, or the thanks page stops.
3. Add the row to the table above with the reason.
4. The explicit test in `InstallWordsTest` (`theDuaFollowsTheProviderOfThePackAndTheListOfIslamicProvidersIsOnPurpose`) lists which providers are Islamic institutions. Add the new one there, so a change of the flag is always a decision that someone sees in the diff.
5. If the owner has not answered for this provider, set it to `false` and ask. A plain thank you is never wrong, a du'a for someone it was not meant for is.

## Where it connects

- [Natural voice](natural_Voice.md): the table of words, with Ar-Rahman and the provider thanks in it.
- [Downloads decision](../Decisions/downloads.md): thanks and du'a after a download, with the rule above.
- [How downloads are built](../Architecture/downloads.md): where `thanksWords` sits among the parts.
- Fonts (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Fonts/quranic_Register.md`): the register of the Quranic fonts, where each comes from and who is thanked for it.
