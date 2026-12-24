# Contact: the plan

**Asked (owner, 2026-10-30):** "an easy way of people reaching out to us, for example if they want us to take down any images, audio and co. If they have any issues, instead of going against us, simply write us an email." The address is the support mail and the general way to reach us. "A bigger implementation": the address is a variable, and the email-management skill is there if it is needed. The address itself is on [the linker of this folder](linker_Contact.md).

**Corrected (owner, 2026-10-30):** "no, we dont have a is this yours link. this kind of suggest, we were careless and simply took all the resources without thinking. we need a better way of handling this. think of multiple options please and then take something that makes sense, could be a mix". The first version of this plan (a part "Is something here yours?" on the credits hub and a "Want this taken down?" row on every reciter and every photograph) is withdrawn: it pointed at the question and did not answer it. The question is not where the button sits. It is how we handle other people's work so that nobody has a reason to go against us, and what we do, calmly and quickly, when someone still writes. That is six parts, each with its options below, and the direction is a mix of them.

## What is already true

The plan must not claim more than this, and it builds on it:

- Every picture, recording, font and text has a credit page with its maker, its licence and its source, and a missing credit is a hard error ([credit tree](../Thanks/credits_Tree.md)).
- A resource is used when its licence clearly permits our exact use. Otherwise the restriction is recorded and a question to the provider is prepared and left for the owner to send (Permissions (Quran_Resources, `Project_Manag/Docs/External/Permissions/linker_Permissions.md`)).
- Reciter photographs come one by one from Wikimedia Commons, each with its own licence, its identity checked against the page it came from, and a recheck of the colleague's returns before anything is adopted (reciter pictures (Quran_Resources, `Project_Manag/Docs/Internal/Categories/Reciter_Pictures/linker_Reciter_Pictures.md`)).
- A file the reader downloads is used only if its bytes are exactly what we recorded.

## Options, part by part

The owner's rule for complex tasks: weigh the options per part, and the direction may be a mix.

**1. Before anything goes in (the part that answers "careless")**

| | Option | For | Against |
| --- | --- | --- | --- |
| a | Use only what the licence clearly permits for our exact use, and file the evidence in the register at the time | Already our policy; checkable; a Creative Commons use needs no one's leave | A licence is not a relationship: the maker never hears of us |
| b | Ask every provider first, even where the licence permits | Everyone is asked | Hundreds of letters (every photographer on Commons), most never answered, and nothing in the app changes |
| c | Ask the institutions behind the main material first (a recitation library, a text, a font), and send a short courtesy letter before the public launch to the ones whose licence already permits | A name and a person at the other end where it matters, for a handful of letters | The owner writes and sends them; a letter stays unsent until he says yes |

**Chosen: a for everything, c for the institutions.** What is new is the timing: the provider letters (Quran_Resources, `Project_Manag/Docs/External/Communication/linker_Communication.md`) are sent, or consciously dropped, before the public launch, and not after someone has written to us. Decided by the owner on 2026-10-30 (a launch gate, noted in [open issues](../../Live_Working/open_Issues.md#before-the-public-launch)).

**2. Showing the care in the app**

| | Option | For | Against |
| --- | --- | --- | --- |
| a | The credits as built: maker, licence, source | Honest and quiet, a fact and not a claim | Says nothing about how the choice was made |
| b | A short statement on the credits hub: how we choose what is in the app | Two sentences that show the care | A claim has to stay true for every item, so it needs a test like the privacy page has; the words are the owner's |
| c | "Checked on (date)" on every item | The care shown per item | More data to keep true, and noise for the reader |
| d | "Used with the permission of ..." where we hold a reply, in the maker's own words | True and warm | Only where a letter has been answered |

**Chosen: a stays, d comes with each reply that arrives (it is the credit text of that provider), b is decided yes on 2026-10-30: two plain sentences in the owner's words and a claim test, still to write (noted in [open issues](../../Live_Working/open_Issues.md#before-the-public-launch)). c no.**

**3. The open door: where a person finds the address**

| | Option | For | Against |
| --- | --- | --- | --- |
| a | A prompt next to each credit: "Is this yours?" or "Want this taken down?" (the first version) | Fast for a maker | It says we took first and ask later, and it puts "yours" next to every name (owner, 2026-10-30) |
| b | One general page "Contact us" in Settings, About, beside Thanks and Privacy. Its third reason, "About a source or credit", is worded for a correction as well as for a request | Neutral, the usual place, one address for everything | One step from the credit |
| c | A plain "Contact us" row at the end of the credits hub, with the same words as in Settings and nothing about taking down | Where a maker lands | Still a pointer from the credits; it can be added later if letters show that makers do not find the page |
| d | The Privacy page says how to write to us and what that sends | Where a careful person looks for who is behind the app | None |
| e | The address outside the app: the contact line of our own traffic (the `User-Agent` of the file fetcher and of the streaming connection, which shows in a provider's log), the developer contact of the store listing (the stores require one), the website, the README, a `security.txt` on our hosting | Reaches the people who never open the app, among them a provider whose log shows our requests | The store and the website do not exist yet; `security.txt` is only for those who look at the server |

**Chosen: b and d now, and e now where it exists (the two user agents), then with each place as it comes (store listing, website, README). c not now. a never.**

**4. How a letter gets to us**

| | Option | For | Against |
| --- | --- | --- | --- |
| a | A button that opens the reader's own email app with a draft (`mailto:`) | No server, no account, nothing collected; the reader sees and edits every word and sends it themself; works on Android, iOS and desktop | A phone without an email app cannot open it, so the page then says so and shows the address |
| b | A form in the app that posts to a server of ours | One tap, no email app needed | An API and storage of ours (the owner's rule: no API of ours, 2026-10-11), personal data collected, the Privacy page could no longer say that nothing leaves the phone on its own, and the owner asked for an email |
| c | The address only, as text to copy | The simplest | Two steps more for everyone, and a typed address is a place for mistakes |
| d | A web page with the address | Reaches people who never open the app | There is no website yet; it takes the same address when it comes |

**Chosen: a, with c beside it** (the address is always on the page and can be copied). d comes with the website.

**5. What a draft holds**

| | Option | Verdict |
| --- | --- | --- |
| a | The reason and a few empty lines for the reader to fill: what it is, what they would like, who they are | **Yes.** The reader says what it is, in their own words, and the letter is complete without the app knowing anything about it. |
| b | The item the reader came from (its name, its credit, its page) | No: that is the "is this yours" design again, and it needs a route into the page from every credit. |
| c | The app version, the phone, the system | No for now: not needed for a correction or a take-down, and the reader would have to wonder what is in the letter. It can come with a bug report that has its own consent. |
| d | Anything about the reader (what they read, saved, downloaded, where they are) | Never. |
| e | What a failed check of Arabic (Quran) found: the file of the text and the line or surah at fault | **Yes** (2026-12-11): only from the failed check, the reader sees that it goes in, and it holds no word of the text and nothing about the reader. |

**6. What happens after a letter arrives**

| | Option | For | Against |
| --- | --- | --- | --- |
| a | Answer when the owner can, no promise | Honest for one person | A maker waits without a word |
| b | Promise an answer time in the app | Builds trust | Binds the owner, and a broken promise is worse than none |
| c | Take the item out first when the request is credible and the item can be replaced (a photograph, a recording, a font notice), then verify and talk | Fast and calm; this is "instead of going against us" | A false claim can take out good material, which is little harm and can be put back once it is verified |
| d | Verify first, then take out | Fair to us | Slower, and the maker feels doubted |

**Chosen: c, with an answer by hand (no automatic reply: the app sends nothing and we run no server for this) and no promised time in the app (decided by the owner on 2026-10-30).** The steps for each kind of material, and what is still missing, are in the [take-down process](takedown_Process.md).

## The mix

1. **Careful first** (part 1): licence-clear for everything, letters to the institutions before the launch.
2. **Shown, not claimed** (part 2): the credits as built, thanks in the maker's own words where a reply exists, and a short statement of how we choose if the owner agrees.
3. **A neutral door** (parts 3 to 5): the page Contact us in Settings, the part on the Privacy page, the address in our two user agents, and the store listing, website and README when they exist. No prompt on any credit.
4. **Quick and calm afterwards** (part 6): an answer by hand, the item out first when the request is credible, in the [take-down process](takedown_Process.md).
5. **Not built:** a prompt next to a credit, a server form, a ticket system, an automatic reply.

## Where it appears

```text
Settings > About
├─ Thanks                       unchanged: nothing about taking anything down
├─ Check Arabic (Quran)
├─ Privacy                      a part "When you write to us"
└─ Contact us                   the page: three reasons, the address, Copy

Outside the page
├─ the user agent of the app's file fetcher and of its streaming connection: "(contact: <address>)"
└─ later: store listing, website, README
```

Routes follow the rule of the other pages: ids only, so Back, turning the phone and a killed app keep the place. `Contact` is one route without arguments and the start route for the proofs is `contact`.

## What the draft says

The subject starts with the app's name, so the owner knows at a glance where a letter came from: `Tatmain: about a source or credit`, `Tatmain: a mistake`, `Tatmain: hello`. The body is in the reader's voice and plain, with a neutral greeting because the reader may or may not be a Muslim and the words are theirs. For the third reason:

```text
Hello,

I am writing about something in the app: a picture, a recording, a text or a credit.

What it is and where I saw it:

What I would like (a correction, or to have it taken out):

Who I am and how this is connected to me:
```

The draft of this page holds nothing else (a letter that starts at an ayah does: [report a mistake](report_A_Mistake.md)). The address, the three reasons and their words are one catalogue in code (`core/contact` and `feature/settings/about/contact`), so a change is one place.

## The words of the page (natural voice)

- Page title and Settings row: **Contact us** ("Questions, mistakes and anything about a source").
- First line (the serif of an entry): "You can write to us about anything." Then: "A question, a mistake, a thought, or something in the app that you would like us to look at. We will inshallah answer." (Whenever we say "will", it comes with inshallah, [natural voice](../Brand/natural_Voice.md) rule 7.)
- The three reasons: **Ask or tell us something** (A question, an idea or a thank you), **Tell us about a mistake** (Something wrong or missing: a word, a credit, a button), **About a source or credit** (To correct a credit, or to ask us to take something out).
- The address block: "Or write yourself", "Write from your own email app to", the address, and **Copy the address** (the word turns into "Copied" for a moment, as the other copy buttons of the app do).
- Under it, the claim the Privacy page repeats: "This app sends nothing. Your email app sends the letter, and only when you press send."
- No email app: "No email app opened" with "Copy the address below and write from the app you use for email."
- No du'a on this page: it goes only to an Islamic institution ([Thanks and du'a](../Brand/thanks_And_Dua.md)), and the person writing may be anyone.

## Where it lives

- **Code:** `core/contact` (`SupportContact.EMAIL`, `MailDraft`, `MailOpener`, the address with its copy button) and `feature/settings/about/contact` (`ContactScreen`, `ContactReason`); the route `Contact` (start route `contact`) and the row in Settings, About. Lucide icons: `mail`, `circle-alert`, `message-circle`.
- **The `mailto:` link is percent-encoded as RFC 6068 says** (UTF-8, spaces as `%20`, line breaks as `%0D%0A`, never `+`). A broken link would lose a letter without any sign, which is why `MailDraftTest` covers it.
- **`MailOpener` uses the platform's own link opener** and catches only the two documented refusals (`IllegalArgumentException` on Android, `UnsupportedOperationException` in the desktop tool), which show the "No email app opened" state. Anything else stops.
- **The address may break after the `@`** at a large text size and never inside a name. The break is a zero-width space in what is drawn only, so the screen reader and the Copy button have the plain address.
- **The doors outside the page** (the contact line in both user agents, the part "When you write to us" on the Privacy page) are held by the privacy claim test.
- **The reasons share the `RowGroup` of the other lists** (hairlines between the rows only).
- **The owner's phone** has FairEmail as the app for `mailto:` links, so his own tap is the last check ([on the phone](../../Live_Working/Owner_Checks/on_The_Phone.md)).

## Not in this plan

- **Gap: iOS.** No iOS build exists yet. What Compose's iOS link opener does when no app takes a `mailto:` link is not checked, so the state "no email app opened" is proven only for Android and for the desktop tool. Check it when the first iOS build runs.
- A bug report with logs or screenshots attached: it would send data about the phone and needs its own consent screen.
- Replies, tickets or a status page: the owner answers by email.
- Translations of the page: it follows the app's languages when they come ([natural voice](../Brand/natural_Voice.md), rule 5).
