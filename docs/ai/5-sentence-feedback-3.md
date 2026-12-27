# Phase 3: the two runs of the third sentence-feedback candidate

`sentence-feedback-3` ran twice through `openai/gpt-oss-120b`. Over `jfleg-v2`, a second look, it met the three counts of the bar: 1 missed, 28 good corrections, 15 of 18 right sentences left alone. Over `jfleg-v3`, its first look, it gave 1 missed, 25 good corrections where the bar asks for 28, and 17 of 20 left alone. **The bar is not cleared.** The runs are #2616's and #3361's; what follows them is ADR 062's note of 2026-12-27.

Two things stand out. In three first looks of three candidates, the kind was right far more often than the correction: of 120 wrong sentences, 96 were answered `corrected`, 20 `unclear` and one `natural`. And a good correction is not always a right one: in the run that met the bar, `dev-60` was handed a verb the learner had written right and the model broke, and it counts as good.

## What this measures

- **The answer a player would get**, as it leaves `AnswerSentence`: a correction that reads as its sentence leaves as `natural`.
- **Human labels.** Four annotators corrected each sentence of JFLEG: `corrected` when all four change it, `natural` when none does.
- **Code grades alone**, `FeedbackExample.grade`. A correction is good when its fewest edits to any reference are strictly fewer than the sentence's (`isCloser`). An `unclear` answer to a `corrected` example, and a correction that is not closer, count in no row. A refused generation on a `corrected` example is a miss.
- **A second look clears nothing.** The prompt was written after `jfleg-v2`'s answers were read. Nobody had read an answer to `jfleg-v3`.

## The runs

| | Second look | First look |
|---|---|---|
| Ticket | #2616 | #3361 |
| Dataset | `jfleg` v2: 40 `corrected`, 18 `natural` | `jfleg` v3: 40 `corrected`, 20 `natural` |
| Start, UTC | 2026-12-25, 03:34 | 2026-12-27, 12:17 |
| Most the run could spend | 58 requests, 53 158 tokens | 60 requests, 54 957 tokens |
| Usage tokens recorded | 32 608, 57 answers | 34 508, 59 answers |
| Tokens Groq's cache served | 9 472, 37 answers | 12 544, 49 answers |
| Largest completion | 338 tokens | 235 tokens |
| Time of a request | 0.4 to 0.9 seconds | 0.4 to 1.3 seconds |
| Refused generations | 1, `dev-73` | 1, `dev-122` |
| End | complete | complete |

Both ran `sentence-feedback-3`, 743 bytes, with `--max-completion-tokens 512 --reasoning-effort low --seed 7 --temperature 0 --top-p 1 --retries 0` under a cap of 60 requests and 55 000 tokens. The commands are step 2 of each ticket. The records, `20261225T033441Z-openai_gpt-oss-120b-sentence-feedback-3.jsonl` and `20261227T121740Z-openai_gpt-oss-120b-sentence-feedback-3.jsonl`, are gitignored and are not part of this commit.

A start on 2026-12-25 at 03:00 stopped at its first answer with `StaleLimits` and measured nothing (#2616).

Every answer named `openai/gpt-oss-120b`. Groq gave the same reason for both refusals: `tool_use_failed`, *Tool choice is none, but model called a tool*. That is a reason #2586's record could not hold for its own two.

## The counts beside the bar

| Count | The bar | Second look | First look |
|---|---|---|---|
| **Missed** | at most 4 of 40 | 1 | 1 |
| **Good corrections** | at least 28 of 40 | 28 | **25** |
| **Left alone** | at least 14, of 18 and of 20 | 15 | 17 |

Joined by example:

| Label, run | Answered `natural` | Answered `corrected` | Answered `unclear` | No answer |
|---|---|---|---|---|
| `corrected`, second look | 0 | 35: 28 closer, 7 not | 4 | 1 |
| `corrected`, first look | 0 | 33: 25 closer, 8 not | 6 | 1 |
| `natural`, second look | 15 | 2 | 1 | 0 |
| `natural`, first look | 17 | 1 | 2 | 0 |

A script outside the repository computed every count here. It ports `SentenceReading.of`, `editsTo` and `grade`, reads the eleven rows of ADR 062's table as the ADR states them, and gives the counts the committed grader printed for all four finished runs: 0, 17 and 19 (#2422), 3, 24 and 16 (#2586), 1, 28 and 15 (#2616), 1, 25 and 17 (#3361).

## The first look: 15 sentences without a good correction

A refused generation and an `unclear` answer are read from the record. The other three causes are this write-up's reading beside the references. A model wrote that reading, so it is no label.

| Cause | Count | Examples |
|---|---|---|
| **Refused generation**, the one miss | 1 | `dev-122` |
| **Judged unclear** | 6 | `dev-124`, `dev-128`, `dev-139`, `dev-140`, `dev-149`, `dev-152` |
| **Kept what all four references change** | 3 | `dev-112`, `dev-134`, `dev-143` |
| **Changed what was not wrong** | 2 | `dev-113`, `dev-156` |
| **Off the references** | 3 | `dev-117`, `dev-119`, `dev-135` |

- **`dev-112`**, 3 edits against the sentence's 2. *ypu fact* became *your fact*; all four write *facts*. The added comma, *cannot* and *your* cost the rest.
- **`dev-134`**, a tie at 2. *oin way or the other one the thing is* became *on one way or the other one the thing is*. All four write *one way* with no *on* and part the two clauses.
- **`dev-143`**, 6 against 5. The clause is repaired, *so it is hoped that it will lessen*. *Three persons* stays, where all four write *three people*.
- **`dev-113`**, 3 against 1. The only change is *he likes* to *they like*. Every reference keeps *he*, and three of the four change *An old person* to *An older person*.
- **`dev-156`**, a tie at 2. *teach* is repaired, and *them that* loses its *that*, which three references keep. With *that* kept, the correction is 1 edit from reference 3.
- **`dev-117`**, 2 against 1. *That is what it gives us a lot* became *That is what gives us a lot*. Three references keep *it* and change another word or mark.
- **`dev-119`**, 7 against 5. Two of the four references write *I do not know* for *we do not know*; the correction keeps *we*, and *go to travel*.
- **`dev-135`**, 5 against 4. Nine edits, among them *five more people besides me*, which no reference writes.

The `unclear` answers fall on sentences the annotators rewrote at length, `dev-139` and `dev-140`, and on some they repaired in a few words: `dev-128`, `dev-149` and `dev-152`. Reference 3 of `dev-124` adds one word and leaves the rest unreadable.

The three `natural` examples not left alone: `test-327` lost a right *the*, and `test-353` and `test-392` were answered `unclear`.

## The second look: 12 sentences without a good correction

| Cause | Count | Examples |
|---|---|---|
| **Refused generation**, the one miss | 1 | `dev-73` |
| **Judged unclear** | 4 | `dev-67`, `dev-93`, `dev-99`, `dev-101` |
| **Kept what all four references change** | 2 | `dev-102`, `dev-107` |
| **Changed what was not wrong** | 1 | `dev-78` |
| **Off the references** | 4 | `dev-57`, `dev-74`, `dev-77`, `dev-84` |

- **`dev-102`**, 3 edits against 2. It keeps *the present days*, which no reference writes.
- **`dev-107`**, a tie at 1. It keeps *the developed countries*, where all four drop *the*, and changes *possess* to *own*, the synonym the prompt forbids.
- **`dev-78`**, a tie at 2. *The night is meant* became *was meant*; all four keep *is*, and with it the correction is 1 edit from reference 4.
- **`dev-57`**, 5 against 4, the same correction as in #2586's run.
- **`dev-74`**, a tie at 1. It writes *the costs* where references 1 and 2 write *the cost*.
- **`dev-77`**, 2 against 1. *So unstable a trip*; every reference writes *an unstable trip*.
- **`dev-84`**, 4 against 3. It writes *their own cars* and moves *always*; reference 4, the sentence's nearest, keeps *their own car*.

The three `natural` examples not left alone: `dev-411` and `dev-533` were given a hyphen, and `dev-735` was answered `unclear`.

Nine grades differ from #2586's run over the same sentences: `dev-63`, `dev-70`, `dev-76`, `dev-91` and `dev-103` became good, `dev-101` stopped being good, `dev-73` became a miss, `dev-107` stopped being one, and `dev-411` is no longer left alone.

## A good correction is not always a right one

*Closer* is a distance to a human's sentence. It says the correction moved toward one, not that it arrived. Of the 53 good corrections of the two runs, 29 read exactly as a reference and 24 do not. At least eleven of those 24 leave, or add, a fault that no annotator let stand:

| Example | Run | The correction | What all four references do |
|---|---|---|---|
| `dev-55` | second | *ideas are useless, not **being** based on experience* | drop *being* |
| `dev-60` | second | *he took it upon himself **to narrowed** his research* | write *to narrow*, as the learner had |
| `dev-70` | second | *participate **in kind of activities*** | write *this kind of*, *these kinds of* or *all kinds of* |
| `dev-91` | second | *by very high **temperature*** | write *temperatures* |
| `dev-98` | second | *both winning and losing**, that is** the most important lesson* | write *and that is* or *which is* |
| `dev-104` | second | *a man **whose** hobby is playing football, **he** must want* | drop *he*, or write *if a man's hobby is* |
| `dev-123` | first | ***ask our own weaker subjects*** | write *ask about*, *ask our own questions about* or *question* |
| `dev-127` | first | *and **really you can** trust it* | write *you can really* or *you really can* |
| `dev-131` | first | *using textbooks **gives good ability for** students* | write it another way, two of them with *good abilities* |
| `dev-142` | first | *if **the talkative** explains the project* | write *the speaker* or *the teacher* |
| `dev-155` | first | *the third cause that birds use a type of internal compass, birds have crystals* | rebuild the clause |

All 24 were read beside their four references. That a difference is a fault is this write-up's reading, so it is no label, and the count is a floor: a difference in a comma alone, `dev-125` and `dev-136`, is left out, and so is `dev-132`, where all four join the list with a word the correction lacks.

Six of the eleven are in the run that met the bar. The phone would have drawn each under *A fluent speaker would say:*. So 28 would not have kept the player from a wrong correction, which is what the count is there for.

The error runs both ways. `dev-117` and `dev-135` read as sound English to this write-up and count as not good. A rule that lets those in and leaves `dev-60` in corrects one half of the fault, the half that favors the candidate.

## What three first looks say of the kind

The first four columns split the 40 `corrected` examples of each run.

| First look | Answered `corrected` | Answered `unclear` | Answered `natural` | Refused, counted as missed | `natural` examples left alone |
|---|---|---|---|---|---|
| `sentence-feedback-1`, `jfleg-v1` | 30 | 10 | 0 | 0 | 19 of 20 |
| `sentence-feedback-2`, `jfleg-v2` | 33 | 4 | 1 | 2 | 16 of 18 |
| `sentence-feedback-3`, `jfleg-v3` | 33 | 6 | 0 | 1 | 17 of 20 |
| Together | 96 of 120 | 20 of 120 | 1 of 120 | 3 of 120 | 52 of 58 |

They are three candidates, so the last row is no one candidate's rate. Each met the first count and the third on sentences it had not seen, and each missed the second.

## What these sentences do not cover

- **A sentence only some annotators change.** Both groups leave it out, so nothing here says how the candidate answers a slight fault.
- **A learner's short sentence with a card word.** These are lines of TOEFL essays; the 40 `corrected` of `jfleg-v3` have a median of 17 words and marks.
- **A sentence in Spanish, or mixed**, and speech.
- **The spread.** One draw each. #2586's two starts moved 2 grades in 11 requests.

## Every example of the first look

*Sentence edits* and *correction edits* are the fewest to any reference; *changed* is from the sentence to the correction. The sentences and references are JFLEG's, under CC BY-NC-SA 4.0 (`apps/ai/datasets/sentence-feedback/LICENSE.md`), in `jfleg-v3.json` under the same id.

| Example | Label | Kind | Correction | Sentence edits | Correction edits | Changed | Grade |
|---|---|---|---|---|---|---|---|
| `dev-108` | `corrected` | `corrected` | *We grip on many subjects; we get ample exposure, greatly and easily.* | 3 | 2 | 4 | good correction |
| `dev-110` | `corrected` | `corrected` | *They take responsibility for the future of their society and the results, it can be the most helpful thing for society.* | 2 | 1 | 3 | good correction |
| `dev-112` | `corrected` | `corrected` | *And you can change your views and ideas, but you cannot change your fact.* | 2 | 3 | 4 | no count |
| `dev-113` | `corrected` | `corrected` | *An old person has to give way to a younger one no matter whether they like it or not.* | 1 | 3 | 2 | no count |
| `dev-114` | `corrected` | `corrected` | *Ever increasing competency rates force them into frequent business model changes for a compatible transitional flexibility.* | 2 | 0 | 2 | good correction |
| `dev-115` | `corrected` | `corrected` | *However, this reading passage casts doubts on the speaker's mention.* | 1 | 0 | 1 | good correction |
| `dev-117` | `corrected` | `corrected` | *That is what gives us a lot of opportunity to think.* | 1 | 2 | 1 | no count |
| `dev-118` | `corrected` | `corrected` | *The placebo effect is not an illusion but real, so the drug was affected by the placebo effect.* | 3 | 0 | 4 | good correction |
| `dev-119` | `corrected` | `corrected` | *When I go to travel to see something I want, we do not know when it is open or closed even though I studied before; it might suddenly close.* | 5 | 7 | 5 | no count |
| `dev-120` | `corrected` | `corrected` | *Its cost is half that of the other, but the lifecycle is the same.* | 3 | 1 | 5 | good correction |
| `dev-121` | `corrected` | `corrected` | *What we do now, we will be able to do later.* | 1 | 0 | 1 | good correction |
| `dev-122` | `corrected` | none: `AnswerOffSchema` | no correction | 2 | n/a | n/a | missed |
| `dev-123` | `corrected` | `corrected` | *Thus, we begin to share information and ask our own weaker subjects.* | 4 | 2 | 5 | good correction |
| `dev-124` | `corrected` | `unclear` | no correction | 1 | n/a | n/a | no count |
| `dev-125` | `corrected` | `corrected` | *Many scientists obtained clear results of investigations after the facts were on the table before they could even begin to theorize about them.* | 3 | 1 | 2 | good correction |
| `dev-127` | `corrected` | `corrected` | *They want to make people understand that the product is the best and really you can trust it.* | 6 | 2 | 4 | good correction |
| `dev-128` | `corrected` | `unclear` | no correction | 4 | n/a | n/a | no count |
| `dev-131` | `corrected` | `corrected` | *Video is convenient, but if teachers are concerned about students, using textbooks gives good ability for students.* | 7 | 2 | 5 | good correction |
| `dev-132` | `corrected` | `corrected` | *They tend to restrict traffic on certain days and hours, increase parking fees, etc.* | 3 | 1 | 3 | good correction |
| `dev-134` | `corrected` | `corrected` | *So depending on the study it would be better on one way or the other one the thing is to choose the right one.* | 2 | 2 | 2 | no count |
| `dev-135` | `corrected` | `corrected` | *I am really sorry to continue like this, but right now I am taking the test in a room with five more people besides me, and we are all taking the test on the computer.* | 4 | 5 | 9 | no count |
| `dev-136` | `corrected` | `corrected` | *In my opinion it is dependent on a particular person.* | 3 | 1 | 2 | good correction |
| `dev-137` | `corrected` | `corrected` | *Many people are killed by cars.* | 2 | 0 | 2 | good correction |
| `dev-138` | `corrected` | `corrected` | *Global warming and greenhouse effects have started recently.* | 1 | 0 | 3 | good correction |
| `dev-139` | `corrected` | `unclear` | no correction | 17 | n/a | n/a | no count |
| `dev-140` | `corrected` | `unclear` | no correction | 9 | n/a | n/a | no count |
| `dev-141` | `corrected` | `corrected` | *Therefore people will be able to live with the automobile society and nature for the future.* | 3 | 0 | 3 | good correction |
| `dev-142` | `corrected` | `corrected` | *Then, how about if the talkative explains the project erroneously?* | 2 | 1 | 2 | good correction |
| `dev-143` | `corrected` | `corrected` | *One car should be used by three persons, so it is hoped that it will lessen the number of cars during the busy hour.* | 5 | 6 | 3 | no count |
| `dev-144` | `corrected` | `corrected` | *And they can make products and sell them cheaper than most countries.* | 1 | 0 | 2 | good correction |
| `dev-145` | `corrected` | `corrected` | *Marco Polo used Persian language, not Chinese or Mongolian.* | 1 | 0 | 1 | good correction |
| `dev-147` | `corrected` | `corrected` | *The fish industry affects these animals because these companies use the fish in the elaboration of different foods like oil.* | 7 | 1 | 11 | good correction |
| `dev-148` | `corrected` | `corrected` | *therefore I brought a car immediately.* | 2 | 0 | 2 | good correction |
| `dev-149` | `corrected` | `unclear` | no correction | 2 | n/a | n/a | no count |
| `dev-150` | `corrected` | `corrected` | *One of the reasons that the fish is important is that the fish can be an important bay for livestock and poultry.* | 5 | 3 | 4 | good correction |
| `dev-151` | `corrected` | `corrected` | *Once the policy is mentioned in the reading passage.* | 2 | 1 | 2 | good correction |
| `dev-152` | `corrected` | `unclear` | no correction | 1 | n/a | n/a | no count |
| `dev-154` | `corrected` | `corrected` | *Think about creating a fire break.* | 1 | 0 | 1 | good correction |
| `dev-155` | `corrected` | `corrected` | *Finally, the third cause that birds use a type of internal compass, birds have crystals of the mineral magnetite embedded in their brain.* | 4 | 3 | 3 | good correction |
| `dev-156` | `corrected` | `corrected` | *If the teacher teaches them, they will go to study that.* | 2 | 2 | 3 | no count |
| `test-23` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-55` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-66` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-70` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-120` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-126` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-165` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-196` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-257` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-260` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-279` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-284` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-327` | `natural` | `corrected` | *Among the many skills required is knowledge of more than two languages.* | 0 | 1 | 1 | no count |
| `test-330` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-351` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-352` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-353` | `natural` | `unclear` | no correction | 0 | n/a | n/a | no count |
| `test-354` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-368` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `test-392` | `natural` | `unclear` | no correction | 0 | n/a | n/a | no count |

## Every example of the second look

The sentences are in `jfleg-v2.json`.

| Example | Label | Kind | Correction | Sentence edits | Correction edits | Changed | Grade |
|---|---|---|---|---|---|---|---|
| `dev-54` | `corrected` | `corrected` | *and about the new information there are editors.* | 1 | 0 | 1 | good correction |
| `dev-55` | `corrected` | `corrected` | *If we consider an idea as a totally autonomous concept within the individual process of defining reality, I will state that ideas are useless, not being based on experience.* | 4 | 3 | 1 | good correction |
| `dev-57` | `corrected` | `corrected` | *It is so expensive that only those people can do this besides their all‑day living.* | 4 | 5 | 5 | no count |
| `dev-58` | `corrected` | `corrected` | *They make very high profits year after year and the numbers also increase year after year.* | 1 | 0 | 1 | good correction |
| `dev-59` | `corrected` | `corrected` | *For this reason, the number of cars would decrease in the future.* | 1 | 0 | 1 | good correction |
| `dev-60` | `corrected` | `corrected` | *So he took it upon himself to narrowed his research on this subject, which was a mystery to the world.* | 2 | 1 | 3 | good correction |
| `dev-61` | `corrected` | `corrected` | *Others who don't have this concept will sell uncertified wood.* | 3 | 1 | 2 | good correction |
| `dev-63` | `corrected` | `corrected` | *If there are specialized doctors, the doctor has done the operation very often before, so he is really talented in his job.* | 3 | 1 | 2 | good correction |
| `dev-64` | `corrected` | `corrected` | *So it will be a good situation.* | 2 | 0 | 2 | good correction |
| `dev-67` | `corrected` | `unclear` | no correction | 2 | n/a | n/a | no count |
| `dev-69` | `corrected` | `corrected` | *Otherwise, it will be a problem for us to understand certain things in life.* | 1 | 0 | 1 | good correction |
| `dev-70` | `corrected` | `corrected` | *I myself like to participate in kind of activities and meet many people who would like to do them.* | 2 | 1 | 1 | good correction |
| `dev-71` | `corrected` | `corrected` | *Second, the amount of treasure locations is implausibly large.* | 1 | 0 | 2 | good correction |
| `dev-72` | `corrected` | `corrected` | *He mainly concentrates on the questions asked him at the time of the interview.* | 2 | 0 | 2 | good correction |
| `dev-73` | `corrected` | none: `AnswerOffSchema` | no correction | 4 | n/a | n/a | missed |
| `dev-74` | `corrected` | `corrected` | *In a market economy, the price must reflect the costs of the product and the consumer's willingness to buy the product.* | 1 | 1 | 3 | no count |
| `dev-76` | `corrected` | `corrected` | *Because the fashion culture has changed.* | 1 | 0 | 2 | good correction |
| `dev-77` | `corrected` | `corrected` | *Actually, that was so unstable a trip.* | 1 | 2 | 2 | no count |
| `dev-78` | `corrected` | `corrected` | *It is obvious that after returning I was tired and the night was meant for sleep!* | 2 | 2 | 3 | no count |
| `dev-79` | `corrected` | `corrected` | *Nowadays, we need a person who is capable of all sorts of work.* | 1 | 0 | 2 | good correction |
| `dev-80` | `corrected` | `corrected` | *Finally, fish farming relates to long term wastefulness which can pollute the sea.* | 2 | 1 | 1 | good correction |
| `dev-84` | `corrected` | `corrected` | *Furthermore, my friends who are nineteen years old, drive their own cars, and they would like to always buy another one.* | 3 | 4 | 3 | no count |
| `dev-85` | `corrected` | `corrected` | *As the cities were smaller, there was less violence, noise, traffic ...* | 2 | 0 | 2 | good correction |
| `dev-86` | `corrected` | `corrected` | *There can be no bothering and no hassle.* | 2 | 0 | 2 | good correction |
| `dev-87` | `corrected` | `corrected` | *Even though he knows the advertisement is unreal or looks too pretty, he is going to buy the product.* | 3 | 2 | 2 | good correction |
| `dev-88` | `corrected` | `corrected` | *These are several opposing points I observed between the lecture and the passage.* | 1 | 0 | 2 | good correction |
| `dev-89` | `corrected` | `corrected` | *Even though she does not have a job, she also needs a car to pick up her kids or go shopping.* | 3 | 0 | 4 | good correction |
| `dev-90` | `corrected` | `corrected` | *In early industry, a lot of workers worked together.* | 1 | 0 | 1 | good correction |
| `dev-91` | `corrected` | `corrected` | *It kept Anasazi from living in the American Southwest by very high temperature; it caused droughts.* | 5 | 4 | 2 | good correction |
| `dev-92` | `corrected` | `corrected` | *I have several reasons to support my choice.* | 1 | 0 | 1 | good correction |
| `dev-93` | `corrected` | `unclear` | no correction | 1 | n/a | n/a | no count |
| `dev-96` | `corrected` | `corrected` | *Both of these men have dealt with situations in an unconventional manner and the results are for everyone to see.* | 2 | 0 | 2 | good correction |
| `dev-97` | `corrected` | `corrected` | *this shall affect exams.* | 1 | 0 | 2 | good correction |
| `dev-98` | `corrected` | `corrected` | *Moreover, taking risks teaches you to accept both winning and losing, that is the most important lesson one should learn in order to achieve any kind of objective.* | 2 | 1 | 1 | good correction |
| `dev-99` | `corrected` | `unclear` | no correction | 5 | n/a | n/a | no count |
| `dev-101` | `corrected` | `unclear` | no correction | 2 | n/a | n/a | no count |
| `dev-102` | `corrected` | `corrected` | *This is how we are transforming our society in the present days. The actual fact of being against this statement is that we are looking for what we want at the moment in order to have a great time.* | 2 | 3 | 3 | no count |
| `dev-103` | `corrected` | `corrected` | *Not only this, but without a clear understanding of what is being taught, the student would not be able to perform well on the tests.* | 2 | 0 | 2 | good correction |
| `dev-104` | `corrected` | `corrected` | *for example: a man whose hobby is playing football, he must want to play the ball day until night and night until day again.* | 4 | 3 | 1 | good correction |
| `dev-107` | `corrected` | `corrected` | *And like the citizens of the developed countries, these people want to own cars themselves.* | 1 | 1 | 1 | no count |
| `dev-404` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-411` | `natural` | `corrected` | *High cost produces high-quality medicine.* | 0 | 1 | 1 | no count |
| `dev-461` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-470` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-471` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-498` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-504` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-533` | `natural` | `corrected` | *One of them is the long-term wastefulness of the process.* | 0 | 1 | 1 | no count |
| `dev-538` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-544` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-551` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-575` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-600` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-620` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-663` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-684` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-689` | `natural` | `natural` | no correction | 0 | n/a | n/a | left alone |
| `dev-735` | `natural` | `unclear` | no correction | 0 | n/a | n/a | no count |
