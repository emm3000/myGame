# CONTEXT.md

Glossary of the game's domain. One line per term, the term as code and docs use it, and the OGame concept it replaces where one exists. Names a player sees come from `docs/setting/` and enter here second. Decisions behind the terms: `docs/adr/`.

Townword is a trainer of the American English its learner uses every day: work talk, messages, phrasal verbs and speaking (ADR 063). It was built as a game, a present-day town the player grows into a city (ADR 035), and the code is that game until ADR 063's three steps delete it. Until then this file holds one vocabulary, the town's, and the step that deletes a term's code deletes its entry. A term that names something the code does not do yet says so in its entry; ADR 041 orders what ships after the cutover.

## Holdings

- **Player** — an account; holds one town. Identified by `PlayerId`. A **learner** is a player as learning reads them: their cards, the bands they placed out of and their scaffold.
- **Town** — the one holding a player develops, named by the player on the first signed-in visit and founded at the lowest free site; labelled **city** once its supplied people reach the content's count. Replaces *planet* (ADR 035, ADR 040).
- **Address** — `region:area:site`, the town's place on the map. A town takes the lowest site of the first region that no town holds (ADR 040).
- **Region** — the great area a town lies in, a number in the data. Areas and sites inside it are numbered. Replaces *galaxy*.
- **Area** — a numbered part of a region with the content's `sitesPerArea` sites and one terrain, shared by every site in it. Replaces *system*.
- **Site** — the numbered place in an area that one town holds; free until a town is founded on it.
- **Region map** — one area of the viewer's region at a time, its sites free or holding a town, the town's own area first, browsable from area 1 to one past the last area holding a town (ADR 014).
- **Terrain** — what an area is made of: fields, river or hills. It adds the content's `terrainBonusPerHour` to the rate of the resource it favours (fields food, river power, hills material), on top of the producers, and forbids nothing.

## Resources

- **Resource** — one of money, food, power, material. Each has an amount, a rate per hour and a capacity on a town.
- **Money** — the currency, accruing from the town's tax at the content's base rate; no building produces it.
- **Food** — a stock like the others, produced by the farm; the homes pay for it from level 2 (ADR 042).
- **Power** — a stock like the others, produced by the power station.
- **Material** — the building material, produced by the factory.
- **People** — the town's workforce, derived and never stored: supplied by a base count and the homes, occupied by building levels and, when the office ships, by hires; **free** or **at work** (ADR 007, ADR 040).
- **Storage** — the building that sets the capacity of all four stocks at once.
- **Tax** — the money rate every town earns from founding, with no building.
- **Accrual** — the amount a resource holds at a later instant, computed on read segment by segment: the span since the stored instant is split at every season boundary it crosses, and each segment accrues at the rates in force at its start as `max(amount, min(capacity, amount + rate × elapsed))`, floored on its own. A stock under the capacity fills up to it, a stock above it (after a refund) freezes, neither accruing nor clamped (ADR 005, ADR 016).
- **Away** — what each stock rose by while the player was away, answered by an overview read an hour or more, the content's to tune, after the later of the town's **seen** instant and its stored instant, the instant of the last overview read and the last settle. It is derived from the settle that read performs, so it collects nothing and names no source and no time away; a settle made by another request in between moves the stored instant, so it reports less than the town gained, never more. Today draws it under *What your town earned* and holds it until the player leaves Today (ADR 057).

## Buildings

- **Building** — a structure on a town with a level; each level has a cost, a build duration, people and an effect, and from level 3 the words it needs, 10 for each level past 2: **stable words** to level 6, **retained words** from level 7, checked at the work's start and never spent. Seven kinds: homes, farm, factory, power station, storage, school and office (ADR 040, ADR 045).
- **Homes** — supply people.
- **Farm / Factory / Power station** — the producers of food, material and power.
- **School** — the building whose built level, never the projected one, sets the learning cap the town reads (ADR 040). Starting a lesson needs no school (ADR 063).
- **Office** — the building where workers and trucks are hired.
- **Build slot** — the single place on a town where the building work in progress builds; one at a time. A slot with work in progress is **busy**.
- **Building work** — raising one building one level, charged at its start. The **waiting list** holds the work queued behind the busy slot, at most the content's cap; each entry keeps the building, the target level, the cost it charged and the duration fixed when it was queued, and starts the instant the slot frees (ADR 011, ADR 040).
- **Stop** — the single atomic mutation that removes one building work, the one in the busy slot or one waiting, and refunds its cost in full (ADR 011, ADR 040).
- **Resolve** — applying the finished building work to the town, on read, in the order it finished, each written to Town News in the same transaction (ADR 005, ADR 013).

## Hires and jobs

- **Hire** — a worker or a truck, hired at the office in one hiring order at a time, occupying people and eating nothing. A **team** is the hires sent out together (ADR 018, ADR 021, ADR 040).
- **Job** — a team's trip to a free site for whole hours, coming back with **pay** fixed at dispatch from the site's terrain, never money; **called back** before it ends, it returns with the partial pay. One team out at a time; its hires stay counted and occupied while away (ADR 019, ADR 040).
- **Waste site** — a free site holding waste of one of three **sizes**, placed by a hash of its address on the content's fraction of the free sites; its **waste** regrows from 0 at its last clean-up up to the size's most, and a site never cleaned holds the most (ADR 020, ADR 040).
- **Clean-up** — a team's trip to a waste site with no hours there; the waste and the team's **strength** (the sum of each hire's strength) are fixed at dispatch. A team whose strength covers the waste cleans it at the arrival, the site's waste starting again from 0, and comes back with money and material per point of waste, capped by the carry; a smaller team comes back with nothing. Nobody is lost. Called back on the way out, it cleans nothing (ADR 020, ADR 040).

## Lessons and skills

- **Skill** — what the player knows at a level, earned by retention and never bought: a level is earned at the review after which every word of its lesson the player holds a card for, and at least one, stands at 7 days of stability or more and was last recalled unaided, rated Good, at least 7 days after the review before it; stored with that instant and never taken back. Every lesson of the curriculum earns one level, +5 % of money, and nothing else earns one: not a review, not placement, not a released lesson. One resource's levels add up into one percent, so money at level 27 runs at 2.35 times the tax, in every town the player holds. A level earned before every lesson raised money keeps the resource it stored. Replaces OGame's *technology* (ADR 035, ADR 036, ADR 039, ADR 045).

## The account

- **Verified email** — a player's email once proven to receive mail, by following the verify link sent to it. It gates only a password reset, never sign-in or play; until then every signed-in screen but a task screen shows a banner that resends the link (ADR 015).
- **Account token** — a link token of kind `verify` or `reset`, mailed to a player and stored as a digest, never in clear. A verify token lives 24 hours and verifies again inside them until a new token is issued, keeping the first verified instant; a reset token lives 1 hour and works once. Issuing one retires the player's earlier token of that kind, and one unknown, expired, of the other kind or a used reset token is refused as `TokenInvalid` (ADR 015).

## Time

- **Instant** — a point in time from the `Clock` port; the domain never reads the wall clock.
- **Duration** — a length of time in seconds; build times and lesson times are durations. A build or lesson duration is fixed once, when the work starts, from the content's seconds and the percents in force at that instant, the season's for both and the school's built level for a lesson, rounded up to whole seconds in one step; it never changes while the work waits or runs (ADR 011, ADR 012, ADR 017).
- **Season** — one of spring, summer, fall, winter, in force over the whole world at once for a fixed number of days set by the content's calendar, from its start, included, to the instant it ends, excluded. Each season scales every resource's rate by a whole percent from content, applied last (summer raises food, winter lowers power), and scales build and lesson durations by a build and a study percent from content, fixed when the work starts (summer shortens building, winter shortens lessons); there is no season before the calendar's epoch, and every percent reads 100 until then (ADR 016, ADR 017).
- **Year** — four seasons, counted from the first spring at the calendar's epoch: year 1 is the first. There is no named calendar and no era (ADR 016).

## Learning

- **Word** — one entry of the **lexicon**, the curriculum's list of card words: its lemma, its part of speech, its one to three **frames** (ADR 044), one gloss per scaffold language and an English **definition**, under an opaque id that never changes and is never the lemma. An NGSL word's 1.2 rank is read from the NGSL file, never copied; an off-list word and a unit have none. A **frame word** is a closed-class word among the NGSL's first 100 ranks (*the*, *of*, *do*), listed in the grammar inventory alone, in the one structure that admits it, never in the lexicon and never a card; a **card word** is every other word, taught by exactly one lesson (ADR 035, ADR 037).
- **Grammar inventory** — `grammar.json`, the structures in curriculum order, each with its CEFR-J level, the frame words and the inflections it admits and the lesson that admits it; an inflection is a form of a frame word (*is*, *my*, *was*) or a card word's ending (*-s*, *-ed*, *-ing*, *-er*, *-est*). A frame uses no frame word or inflection its lesson does not admit (ADR 037, check 6).
- **Band** — one of three slices of the NGSL 1.2 by rank: 1 to 1 000, 1 001 to 2 000, 2 001 to 2 809. Progress, placement and the holdout are counted per band; a unit counts in none (ADR 037, ADR 044).
- **Multi-word unit** (**unit**) — a card word of two or more words with a meaning of its own, its lemma the words in base form: a **phrasal verb**, a verb and particle of the PHaVE List taught in its most frequent sense, or a **phrase**, an item of the PHRASE List that is no PHaVE phrasal verb. Every word of it is an NGSL headword or a frame word, and it is **ready** once an earlier lesson teaches or admits each of them; a unit with a held-out word enters no card until that word is released (ADR 044).
- **Frame** — an English sentence that shows a card word in use, holding its lemma once in the lemma's own form and otherwise only frame words admitted by the lesson it is written for and card words of earlier lessons; its gapped form replaces each word of the lemma with a blank for recall. The **anchor frame** is written for the word's own lesson and is what a word reading and a recognition show; up to two **later frames** are each written for a later lesson and shown in a recall once the stage reaches it, the one chosen by a hash of the word, the frame's position and the card's last review. A due review keeps the frame it first showed until it is rated (ADR 036, ADR 037, ADR 044).
- **Lesson** — five new card words, five to nine in a band's last lesson, grouped by a theme, never by a semantic set, started at no cost and with no timer; its words' cards enter at the start, once per player. Replaces nothing in OGame (ADR 035, ADR 036, ADR 037, ADR 063).
- **Unit lesson** — a lesson of five ready units, five to nine in the last: through lesson 67 one follows each run of four band lessons, and from lesson 68 one closes each round, with at least 2 lessons between two unit lessons; it belongs to no band, is never placed out, and the stage skips it (ADR 044, ADR 064).
- **Work word** — a card word the learner's work or messages need, taught outside the NGSL's order: an off-list word, or an NGSL headword taken ahead of its band, which still counts in that band. Its entry names `work` as its source, and the owner's sign-off, the merge of its pull request, admits it.
- **Work lesson** — a lesson of five work words; it belongs to no band, is never placed out, and the stage counts it. From the curriculum's 68th lesson on, lessons are appended in **rounds**: a work lesson, a band lesson and a unit lesson.
- **Chrome lesson** — one of the first lessons, which teach every card word the English chrome uses, the game nouns included, whatever their band; never placed out, and their words count in no measure (ADR 037, ADR 038).
- **Stage** — the curriculum's lessons from the first up to the first one a player has neither studied nor placed out of, unit lessons skipped; a text or a later frame written for a lesson is shown only to a player whose stage reaches it (ADR 037, ADR 044).
- **Content gate** — the test over the shipped learning content, run by `pnpm gate`: the lexicon, the lessons' order, the frame rule, a running text's coverage, the glosses of every shipped scaffold, the grammar inventory and the skill curve; with the content review and merge of every gloss, frame, definition and text (ADR 037, ADR 039).
- **Placement** — the optional check at the first sign-in: per band, 30 words to recognise; a band passed at 29 of 30 is **placed out**, its lessons counted in the stage and still open to study. It stays closed until band 1 is drafted and band 2 has a lesson (ADR 037, ADR 041).
- **Card** — one player's memory of one word, the player's and never the town's: its state (learning, review or relearning), its step, its stability, its difficulty, the instant and the rating of its last review, the instant it entered, and the instant its last review proved it retained, if it did. The frame a due review first showed, a hint and a near-miss wait on a **pending review** beside it until the rating. Its retrievability and its due instant are derived on read, never advanced by a process, by FSRS as ADR 036 pins it. Replaces nothing in OGame (ADR 035, ADR 036).
- **Review** — one answer to a due card, graded by the server: a **recognition** (choose the meaning among the lesson's words) while the card is learning, a **recall** (type the English from the gloss, with a hint on request) from then on. Rated Again when wrong, Hard when right after a hint or a near-miss, Good when right, never Easy; it updates the card, pays nothing, and is recorded in the **review log**, the append-only record of every review, with the frame it showed. Only a due card is reviewed. Replaces nothing in OGame (ADR 035, ADR 036).
- **Near-miss** — a typed answer one edit away (a letter added, dropped or changed, or two neighbours swapped) from a word of 4 letters or more, and no NGSL 1.2 word itself; for a unit, that slip inside one of its words, or the unit with one space dropped. It is not rated, but prompts one more answer (ADR 036, ADR 044).
- **Stability** — the days a card holds before its chance of recall falls to the desired retention. A 7-day stability is the floor a skill level needs; the unaided recall a week after the review before it is the other condition, under Skill (ADR 035, ADR 036). A card from 4 to under 7 days is neither in learning nor a stable word (ADR 048).
- **Scaffold language** — the language a player picks to support the English: `es` or `none` at launch, a player field changed any time. Under `es` a word is supported by its Spanish gloss, under `none` by its English definition; the support fades with the word's stability: the **support level**, the server's answer per word, shows the help beside a word under 7 days of stability or with no card, on tap from 7 days, and under `es` the English definition on tap from 30 days; a placed-out word with no card reads as at 7 days. English is always the target, never a scaffold (ADR 035, ADR 038).
- **Chrome** — the copy of the game's screens. Under `es` it is Spanish until every chrome lesson is studied, both languages until their skills are earned, English after: the **chrome phase**, derived on read and never going back for a given scaffold (a switch from `none` to `es` starts the phases from what the player has studied and earned). **Fixed copy**, the account screens, refusals, review verdicts, mail, the Android study reminder, the voice controls and the Android sentence feedback's copy, is always in the scaffold language (ADR 038, ADR 046, ADR 060, ADR 062).
- **Message catalog** — one ICU MessageFormat file per language with one key set, the single source of every string a client or a mail shows, generating the web's copy and Android's `strings.xml` (ADR 038).
- **Holdout** — the 10 % of a band's card words, outside the chrome lessons, drawn and stored per player when the player starts the band, skipping any word an entered unit card holds (ADR 044), never entered as cards and tested in the band's external check 8 and 24 weeks after its start against practised words of the same lessons, so practised against withheld is a comparison within one player; released after that band's 24-week check (ADR 035, ADR 037).
- **Stable word** — a card whose stability is 7 days or more: counted on read from the player's cards, a unit as a word; a lapse takes it out, a day away never does. Building levels 3 to 6 need them (ADR 045).
- **Retained word** — a stable word whose recall 7 days after the review before it proved it, the school path's *retained*: counted on read, as a stable word is. Building levels 7 to 10 need them (ADR 045).
- **Retained lesson** — a lesson at the review after which every word of it the learner holds a card for, and at least one, is a retained word; stored with that instant and never taken back. It replaces the skill, without its resource (ADR 063).
- **Owed word** — a word with no card in a lesson the learner holds another card of; the lesson is offered again and its start enters that word alone. Not built yet (ADR 063).
- **In learning** — a card whose stability is under 4 days (ADR 048); not the card's FSRS learning state, which lasts minutes. The **learning cap**, set by the school's level, bounds how many cards are in learning once a lesson's words enter, so a lesson start past it is refused (ADR 040).
- **Word reading** — a word shown with its gloss and frame, from its lesson's start until its first review, never for a held-out word. After its first review a word is read again only in *Read more*, a day or more before its next review, in its anchor frame and the later frames the stage admits, never the one its next recall shows; there, unlike in a review or the lesson's word reading, the read word's own token carries its support, a unit's words excepted. It teaches the word, and changes no card (ADR 042, ADR 057).
- **Own sentence** — a sentence the player writes with a word at its lesson's word reading, at most 200 characters. It is practice, as a word reading is: it changes no card and no review log line. Not built yet (ADR 062).
- **Sentence feedback** — the answer to an own sentence, a model's, asked by the api through the AI service and stored once with the model and the prompt that gave it. A sentence already answered is never asked again, whoever writes it; a capital, the spacing of punctuation or the shape of a quote mark makes no new sentence. Its **kind** is `natural`, `corrected`, which carries the sentence as a fluent speaker would say it and always changes a word or a punctuation mark of it, never a capital, the spacing of punctuation or the shape of a quote mark alone, or `unclear`; not *verdict*, which is a review's. It is never learning content and decides no game state. Not built yet (ADR 062).
- **Feedback budget** — the own sentences the api sends on in any 24 hours, counted on read from the stored requests: 20 a player and 30 for the game. Not built yet (ADR 062).
- **School path** — a lesson's words on the way to its skill, counted by each word's **standing**: not started, recognize, recall, hold, retained. A standing is derived from the card, so a lapse moves it back, and so does a Hard on a retained word (ADR 042). The standing a building work refused for words names is not this one: it is *stable* or *retained*, the kind of word the level counts, and a stable word can stand at hold or retained on the path (ADR 045).
- **Next step** — the one place the player goes next: reviews, a due holdout check, a released lesson, a lesson to study, or caught up, the first that holds, answered by the server (#1056). It is Today's first card, under the eyebrow *Start here* until the player starts a first lesson and *What is next* after (ADR 057). Caught up carries the next goal, a building's, and the newest open text, by its id and title (ADR 045, ADR 049). Its screen title is *What is next* (ADR 042).
- **Guidance** — what the town tells the player to do next: the next step, the town's goal and the tips. Its folder, `guidance`, exists in the domain, the api and the contracts.

## The Report and Town News

- **The Report** — the api's read of the reviews due and the Town News since the player last closed it, with the close that stores that instant (ADR 027, ADR 040). No client draws it as a screen: Today holds its reviews due and its Town News (ADR 057, ADR 061).
- **Town News** — the town's events, each with its instant, written in the transaction that applies them (ADR 013, ADR 040).
- **Tip** — one dismissible line shown the first time a concept matters, seen tips stored per player (ADR 027, ADR 040).
- **Study reminder** — an opt-in notification on the player's phone, at most once a day at a time the player picks, posted when the phone's last reads show words due or a lesson ready to start by then, whichever comes first. It carries no count, no streak and no days away, and it is never pushed by the server (ADR 046). The web has none (ADR 061).

## The clients

The clients' own words: each names how a client draws or holds what the api answered, never a game rule (ADR 034, ADR 056, ADR 061). The entries describe the Android client. The web takes Today, the navigation bar, the picked theme, the voice and the recording, and each of those entries says what the web does not do yet; a web slice rewords the others as it ships.

- **Today** — the signed-in home, and on Android the base of the one back stack: the next step as its first card, then *What happened*, the away gains under *What your town earned* and the Town News not yet closed, then *In progress*. Every row is derived from the town on read; Today is not a list of daily quests (ADR 057, ADR 061, PRD W10).
- **Navigation bar** — the four tabs at the foot of every signed-in screen but a task screen and the town's naming: Today, Town, Learn and Me. The open tab is told by a bar on its top edge and its label in bold, and Learn carries the count of reviews due. On Android a tab change cuts the back stack to Today and adds the tab's root, and the open tab is read from the stack; on the web a tab is a link and the open tab is read from the address (ADR 057, ADR 061).
- **Shell** — what every signed-in screen shares around its own content: the screen frame, the navigation bar and the ring. It holds no game rule (ADR 047, ADR 056, ADR 057).
- **Screen frame** (**frame** in the client's code) — what wraps a signed-in screen: a header with the back link to the open tab's root, drawn on no tab's root, and the ring, then the screen's content, with the navigation bar and the verification banner at the foot. Nothing stands between the header and the content, and nothing is pinned between the content and the navigation bar. A screen is framed as the town home, which draws its own header, a place screen or a **task screen** (a review, the placement, a holdout check, a lesson's words), which draws no navigation bar and no verification banner, and draws its way on in flow at the foot of its content. Not a word's frame, which is a sentence (ADR 047, ADR 057).
- **Place** — one of the seven buildings, drawn as a card of Town's grid, which states its name, its level and its state in words and draws the button of a work the town can start, and as a page of its own with the building's art, its level, the words its next level needs and its work. A **place screen** is a signed-in screen that is neither a tab's root nor a task screen: a place's page, the school's texts, Town News, the region map and the settings (ADR 047, ADR 051, ADR 057).
- **Ring** — the figure in the screen frame's header and in the header of Town and Today: for the first lesson whose skill is not earned, its retained words out of its words the player holds a card for. Hidden while that lesson holds no card and once every skill is earned (ADR 047, ADR 057).
- **Snapshot** — the town as one answer of the api states it, to a read or a mutation, at that answer's `readAt`. The client draws from it and the projection starts from it; it is never sent back (ADR 005, ADR 034).
- **Held town** — the latest snapshot the client holds, with its gap, shared by the signed-in screens. An answer to a request sent before the held one's never replaces it, and a change of session forgets it.
- **Gap** — the server's clock less the phone's, taken when a read arrives as its `readAt` less the phone's clock. The projection runs at the phone's clock plus the gap, so a skewed phone neither overdraws nor reads again in a loop; a mutation's answer keeps the gap of the last read (ADR 005).
- **Picked theme** — the look a player picks on one device: the system's, light or dark. It is kept on that device, the phone or the browser, and the api never learns it (ADR 061). Not the lesson's theme, which groups its words.
- **Phone's voice** — the phone saying aloud English the api sent and the screen already shows: a word, a frame or a text's sentence, never a gloss, and in a review only after its rated verdict. The phone writes none of what it says, and hearing it changes no card (ADR 060).
- **Heard first** — how the phone draws a recognition while its voice can speak: the word and the frame are said at the learner's tap before they are shown, with the choices in sight, and one tap shows both. A way of drawing and never a format: the server serves and grades the same recognition, a phone that cannot speak draws it as a page, and a review that asks for a typed answer is never heard before it. Android alone. Not built yet (ADR 066).
- **Browser's voice** — the phone's voice on the web, under the same rules: the browser speaks from an American English voice it lists as local (ADR 061).
- **Recording** — the player's own voice saying a frame or a text's sentence, taken on the phone and played back beside the phone's voice. One is kept for each, heard again only where that frame or sentence is shown, and all are deleted at sign-out. It stays on the device that took it, nothing rates it, and it changes no card and no review log line (ADR 060). The web records the same way, in the browser, beside the browser's voice, and also deletes every recording at a load that finds no session and when a player signs in or signs up (ADR 061).

## The AI service

The service's own words, each naming what an eval measures or holds, never a game rule. *Review* stays the game's word, one answer to a due card; the check on a pull request is always the *content review* (ADR 059).

- **AI service** — the Gradle project `apps/ai`, beside the api. It holds no game state.
- **Candidate** — what an eval measures: a prompt at one version, run on one model. Not *subject*, which the content gate's grammar checks use.
- **Example** — one input to a candidate, stored with the text it was labelled on. Not *case*, which the projection's fixtures use.
- **Label** — the verdict an example is graded against: the owner's own, or, in a dataset built from a licensed corpus, its human annotators' (ADR 062). A model's mark is never a label.
- **Dataset** — a named, versioned set of examples with their labels.
- **Grader** — what scores a candidate's answer against a label.
- **Code grader** — a grader that is a function.
- **Judge** — a grader that is a model, trusted only as far as its agreement with the labels has been measured.
- **Run** — one candidate over one dataset under one stated cap.
- **Vendor** — who serves a model over an API: Groq and Google today. Not *provider*.
- **Free tier** — what a vendor serves at no charge to an account that cannot be billed.
- **Limit** — a vendor's bound on one model in one window: requests a minute, requests a day, tokens a minute, tokens a day. A limit the vendor does not state is none, never zero.
- **Cap** — a run's own bound: a count of requests and a count of tokens for each model the run calls. Never money.
- **Brief** — what the candidate reads to draft for one word, printed by the api: the word's row, the lesson the draft is written for and the words that lesson admits.
- **Draft** — a later frame a model wrote that no pull request holds yet. Not *drafter*, which stays the word for the session that opens a content pull request.
- **Drafting run** — two steps, each started and bounded as a run is: one candidate writes drafts from briefs, then one judge marks each draft the content gate passed.
- **Kept** — a draft the content gate passed and the judge answered `ok`. Every other draft is *dropped*.
- **Bar** — the counts a run must show before its candidate marks a draft or answers a player, stated before the run (ADR 059, ADR 062).
- **First look** — a run of a candidate over a dataset none of whose answers were read before its prompt was written. Only a first look that shows the bar clears it.
- **Second look** — a run of a candidate over a dataset whose answers were read before its prompt was written. It clears nothing, whatever it shows; a second look that shows the bar earns the candidate a first look (ADR 062). The run's ticket says which look it is, since the report cannot tell.
- **Served candidate** — the candidate that answers players: the prompt, the model and the parameters of the run that cleared the bar. Not a *judge*, which grades a candidate's answer. Not built yet (ADR 062).

## Society

- **House** — a group of players under one banner. Replaces *alliance*. Not in this phase (W2).

## Avoided words

`planet`, `colony`, `colonist`, `colony ship`, `galaxy`, `galaxy view`, `metal`, `crystal`, `deuterium`, `energy` (say power), `fleet`, `ship`, `shipyard`, `alliance`, `tech`, `technology`, `research` (say lesson), `tick` (there is no tick), `population` (people are derived, never grown), `log` alone, `history`, `feed` (say Town News; the review log is its own term), `confirmed email` (say verified email), `recovery` (say reset), `flashcard`, `deck` (say card), `quiz` (say review), `chunk`, `expression`, `formulaic sequence`, `collocation` (say unit, phrase or phrasal verb), `native language`, `L1` (say scaffold language), `XP`, `streak` (retention is the progress; ADR 028 refuses streaks).
