---
status: accepted for the first version, sections 1 to 8; every step of section 9 is proposed and not decided; *speech recognition itself*, of section 9, taken by ADR 072 for a call, never for a talk
date: 2026-12-24
---
# The learner says it again

## Context

The learner's recorded goal is to speak: American English for work and
job interviews (#1001, ADR 063, section 1). ADR 067 found that speaking
without the page is the gap, and it closed part of it: a sentence the
app wrote is said from memory before it is typed. Nothing in the app
asks the learner to say something of their own. ADR 067 turned down *an
interview question aloud* for then, as its option G, because nobody
could say what was wrong with the answer and the questions needed a
screen.

On 2026-12-24 the owner approved **"Otra vez"**, *say it again*: the
learner speaks about something of their own for 60, 45 and 30 seconds
and hears the first take against the last (#3310, whose first comment is
the proposal). The owner approved this ADR and a first version on
Android **with no model, where nothing leaves the phone**, and nothing
after it. The details below were left to this ADR. It writes no code.

What trunk holds, checked at `22a417246`. Paths are under
`apps/android/`, and a class is named by its file:

- **A take is a frame's and lasts 15 seconds.** `PhoneRecorder.kt:28`
  holds `longestTake`, `MediaPhoneRecorder.kt:160` gives it to the
  recorder, and `:138` names the file by the frame's SHA-256.
- **A take is AAC at 64 000 bits a second**
  (`MediaPhoneRecorder.kt:204-206`): 60 seconds are about 480 KB.
- **Leaving the screen ends a take and keeps what it holds.** The routes
  send `ScreenHidden` at every stop (`LessonWordsRoute.kt:39-42`), and
  `FrameVoice.hide` stops the take (`FrameVoice.kt:49-52`). The activity
  declares no `configChanges` (`AndroidManifest.xml:21-24`), so a
  rotation is such a stop too.
- **A take that cannot start says nothing.** `FrameTakes.kt:60-63` goes
  back to *Record* with no reason.
- **Every take is deleted in one call**, `deleteTakes`, made at a
  sign-out, tapped or ended (`Navigator.kt:74-78`), and after a password
  reset (`ResetPasswordViewModel.kt:57-60`).
- **Preferences may leave the phone.** The manifest names no
  `allowBackup` (`AndroidManifest.xml:15-20`), and Android's Auto Backup
  then copies shared preferences to the user's Google account. The
  session and the takes are out of it, in the no-backup directory
  (`AppBindings.kt:29`, `MediaPhoneRecorder.kt:30`).
- **Nothing keeps the screen on, notices a silenced microphone, tells a
  rotation from a leaving or reads the free space.**
- **Review is one scroll**: the reviews card, the words to work on, the
  open texts (`ReviewTabScreen.kt:78-93`). **Home opens scrolled to the
  lesson that is now** (`LessonsPath.kt:46-49`), so a row above the path
  starts out of sight.

### What the evidence supports, and how far

| The claim | The source | How far it was read, and how strong it is here |
|---|---|---|
| Giving the same talk three times, shorter each time, makes later talks on **new** topics more fluent. Giving three different talks does not | de Jong and Perfetti 2011: talks of 4, 3 and 2 minutes, three sessions in two weeks, high-intermediate students | Method, main results, discussion and conclusion read. 24 students in three groups. The gain four weeks later rests on the 10 of one group; the 5 of the other group that repeated were tested once after. Moderate |
| The students who repeated more of the same words gained more | the same paper, its Table 7 | A correlation. It is why take 2 says that the same words are fine |
| Nobody has to answer | the same paper: *students spoke to a computer* | In part. It was class work run by the author: their notes stayed on the screen, they judged their own delivery between takes, and each got a written report of their pauses after every session. This version has none of that |
| **Inside one session a repeat sounds better whatever it teaches**: both groups improved while they trained, and one kept nothing | the same paper, its discussion | Direct. It is why the last screen claims nothing |
| Repeating against the clock does not make the English more correct | Tran and Saito 2021: 36 students, three 20-minute sessions | The authors' summary read whole, their manuscript in part. The group with no correction did not improve its past tense; the group that a researcher corrected did, for irregular verbs alone. Moderate |
| Time pressure buys fluency, not accuracy | Boers 2014 | Not read here: the publisher refused the page. The proposal read its abstract, and Tran and Saito report *no significant change* in accuracy. Weak |
| Time to prepare helps | de Jong and Perfetti gave 3 to 5 minutes to make notes before the first talk | Part of the design that worked, and never tested apart |

**Nobody has tested takes of 60, 45 and 30 seconds.** They keep the
ratio of 4, 3 and 2 minutes and are a quarter of the length. This ADR
promises no gain. **The first version corrects nothing, so a mistake
said three times is practiced three times.** That is its known price.

## Decision

**On Android, the learner picks something from their own work and says
it three times, in 60, 45 and 30 seconds. The phone keeps the first take
and the last and plays them. It judges nothing, sends nothing and
measures nothing of the voice. If fewer than 8 talks are finished in the
first 30 days, the feature is deleted.**

### The words

- **Talk**: the three takes of one task, one after another.
- **Talk task**: what a talk is about. There are six.
- **Take**: one recording, of a frame (ADR 060) or of a talk.
- **Finished talk**: a talk whose three takes were kept. It is what the
  count counts.

*Say it again*, *Otra vez* in Spanish, is the name the learner sees. In
code it is `Talk`. *Topic* is taken: it is one of Home's two paths.

### 1. The six tasks

Three are said in a normal week, one when code is reviewed, and two in
an interview. Each holds a situation, three questions and **an opening
line in English**, whose Spanish is its meaning and is never said.

| # | Task | Situation | Questions | Opening line |
|---|---|---|---|---|
| 1 | Your daily update | Your team is on the call, and it's your turn. | What did you finish yesterday? · What are you working on today? · Is anything blocking you? | Yesterday I worked on… |
| | Tu daily | Tu equipo está en la llamada y te toca hablar. | ¿Qué terminaste ayer? · ¿En qué trabajas hoy? · ¿Tienes algún bloqueo? | Ayer trabajé en… |
| 2 | A bug you're working on | Someone on your team asks what's going on with it. | What's going wrong, and who does it affect? · What do you think is causing it? · What are you going to do next? | So, there's a bug in… |
| | Un bug en el que trabajas | Alguien de tu equipo te pregunta qué pasa con él. | ¿Qué está fallando y a quién afecta? · ¿Cuál crees que es la causa? · ¿Qué vas a hacer ahora? | Bueno, hay un bug en… |
| 3 | Asking for help | You're stuck, and someone on your team has five minutes. | What are you trying to do? · What have you tried so far? · What do you need from them? | Do you have a minute? I'm trying to… |
| | Pedir ayuda | No logras avanzar y alguien de tu equipo tiene cinco minutos. | ¿Qué intentas hacer? · ¿Qué probaste hasta ahora? · ¿Qué necesitas de esa persona? | ¿Tienes un minuto? Estoy intentando… |
| 4 | A change you made | Someone is reviewing your code and asks you to walk them through it. | What did you change? · Why did it have to change? · What should they look at first? | The main thing I changed is… |
| | Un cambio que hiciste | Alguien revisa tu código y te pide que se lo expliques. | ¿Qué cambiaste? · ¿Por qué hacía falta? · ¿Qué debería mirar primero? | Lo principal que cambié es… |
| 5 | Tell me about yourself | It's the first question in a job interview. | What do you do, and how long have you been doing it? · What work are you proud of? · Why do you want this job? | I'm a software developer, and right now I… |
| | Háblame de ti | Es la primera pregunta de una entrevista de trabajo. | ¿A qué te dedicas y desde cuándo? · ¿Qué trabajo tuyo te da orgullo? · ¿Por qué quieres este puesto? | Me dedico al desarrollo de software y ahora mismo… |
| 6 | A hard problem you solved | The interviewer asks for a real example. | What was the problem? · What did you do to fix it? · How did it turn out? | In one of my projects, we had a problem with… |
| | Un problema difícil que resolviste | En la entrevista te piden un ejemplo real. | ¿Cuál era el problema? · ¿Qué hiciste para resolverlo? · ¿Cómo salió? | En uno de mis proyectos tuvimos un problema con… |

- **The tasks are copy, in `packages/catalog`, and not learning
  content.** They teach no word, enter no card and pass no content gate,
  which checks words and frames. Their review is this pull request's.
- **The opening line is the one fixed copy drawn in English for every
  learner**, with its meaning under it for `es`. `en.json` holds the
  line and `es.json` its meaning, so both files stay in their language.
  `PlayerCopy.kt:14` already holds an English reader; the slice adds one
  read of it.
- **The phone does not say the opening line.** ADR 060 lets it say only
  English the api sent, and that stands.

### 2. A talk, step by step

A talk is a task screen: no navigation bar, a close button, and a bar of
three pieces, one for each take (`MyGamePartsBar`).

| Step | What the page holds | Longest |
|---|---|---|
| Before take 1 | the task, its situation, its three questions, the opening line, the two lines of help, *Nothing is sent*, *Record* | no clock runs |
| Take 1 | the task, the three questions and the opening line | 60 s |
| Take 2, before it and during it | the task and the three questions | 45 s |
| Take 3, before it and during it | the task alone | 30 s |
| The end | section 3 | |

- **Each take starts at a tap on *Record*** and ends at a tap on *Stop*
  or at its longest. Both keep it, and the next step opens by itself.
- **A take under 10 seconds is not kept.** The page says so and stays on
  the same take. Ten is a judgment: an accidental tap is not a talk.
- **The lengths are fixed.** A learner who stops the first take at 40
  seconds still has 45 for the second.
- **The first five seconds have an answer.** That is where a learner who
  goes blank would quit:
  1. the clock waits: nothing runs until *Record*, however long they
     think;
  2. the first words are written for them, and they only finish the
     sentence;
  3. *If you go blank, read the next question and answer it*;
  4. *Missing a word? Say it in your language and keep going.* The talk
     is for the learner's ear, so a Spanish word costs nothing, and
     stopping does.
- **The help leaves take by take**: all of it, then the questions, then
  nothing. By the third the learner has said it twice.
- **Closing a talk before its end deletes its takes.** With no take kept
  yet it asks nothing. After a kept one, the close button and the
  system's back ask once, in place, while a running take goes on:
  *Leave? What you recorded will be deleted.* No half talk is kept or
  resumed.
  The reminder's tap and a mailed link leave without asking, as they do
  on every screen.

### 3. The end: two takes, and nothing else

The end plays the first take and the last, each at a tap and each with
its length. One line says what to listen for: *Where did you stop to
look for a word in the first one? And in the last one?* Another says the
truth: *Saying it again usually sounds smoother. Nobody is checking your
English here.*

**It shows no figure about the voice.** What the phone could measure
without recognizing speech:

| The measure | Could it be true? | Does it help? | Taken |
|---|---|---|---|
| The length of a take | Yes, exactly | No: 60, 45 and 30 are ours, not the learner's. It only says how long the button will play | on the button alone |
| Silence, as stops of a second or more | Only with a threshold of loudness. A café fills a stop, a soft voice becomes one, and some phones raise the volume by themselves. Nobody has measured it on the owner's phone | It is close to what de Jong and Perfetti measured, so it is the one worth having. But inside one talk it would improve for everyone, and it would praise a learner for filling silence with *um* | no |
| Loudness, or a drawn wave | Yes | It decorates | no |
| Words, speed, correct English | Not without a transcript | | no |

A wrong count of stops would be the only claim on the page, and it would
flatter. The learner's ear hears the stops for free.

### 4. Where it lives

**On Review, right under the reviews card and above the words to work
on**: a title, one line and one outlined button, *Talk about your work*.

- **One tap opens the next task, ready to record.** The next task is the
  one after the last finished, in the order of section 1, and the first
  comes after the sixth. *Talk about something else* opens the six in
  place. From Review a take runs in two taps; from Home, in three.
- **It is never in the way of a review.** The reviews keep the first
  place and the filled button, the bar's count and the next step do not
  know that talks exist, and no review and no part of a lesson offers
  one.
- **The end of the reviews offers it too, as a last link, when no word
  was missed**, a lesson's own reviews included. Home opens first, so the
  button on Review is seen only on the way to a review, and this is the
  moment after one. It is drawn only while no review is due: when a word
  comes due, *Start the reviews* takes its place. Closing the talk
  returns to that end. With a word missed, the way on is that word. It
  needs at least one answered review, and waits for the learner read,
  which tells whether another lesson's review is due. If that read is
  lost, it is not drawn.
- **Its place does not move.** While the learner loads, Review is its
  skeleton and the button is not drawn. It arrives with the reviews card,
  above the words to work on, which come later. After a failed read it
  stands under the notice and its retry, and a retry is a loading again
  (`ReviewTabViewModel.kt:86-90`).
- **It needs no network and no word.** A failed read does not take it
  away, and a learner with no lesson studied has it too.
- **It is not on Home.** Home has one thing to do now (ADR 068, section
  2), and a row above its path starts out of sight. It is not on Me,
  which says what the learner knows and asks for nothing.

### 5. What the phone keeps

| What | Where | Until |
|---|---|---|
| The takes of a talk not finished | the no-backup directory | the talk is closed; or, if the process died, the next time a talk opens |
| The second take | the same | the talk is finished |
| The first and the last take of the latest finished talk of each task | the same | the next finished talk of that task replaces them, the learner deletes them, or the session ends |
| Each finished talk's instant and task, and the instant the 30 days started | a file of its own in the no-backup directory | the app is uninstalled |

- **At most 12 takes, about 4.3 MB**: 90 seconds a task, six tasks.
- **A kept talk is opened from its task**: *Listen to your last one,
  from Dec 24* opens the end again over its two takes. It is there to be
  heard before or after a new one, weeks apart, which is a fairer
  comparison than two takes of one talk. A kept talk has both its
  takes or is not offered.
- **The learner deletes a talk at its end**, the same page: *Delete
  both*, then one confirmation in place, since a voice cannot be brought
  back. The count does not go down.
- **A sign-out, tapped or ended, and a password reset delete every
  talk's takes**, by the same `deleteTakes` that deletes the frames'.
- **The count stays at a sign-out.** It holds no voice and no word, and
  losing it would lose the measure. It is a file, not preferences, so
  Auto Backup never copies it: *nothing leaves the phone* holds for the
  count too. Uninstalling the app loses it.
- **No talk is ever sent, logged or shown to the api**, and the api
  never learns that one happened.

### 6. A take longer than ADR 060's, for this alone

- **Every take states its longest when it starts.** A frame's or a
  text's sentence's is 15 seconds, as ADR 060 says. A talk's are 60, 45
  and 30. No other length exists, and no constant of the port stands for
  all of them.
- **One recorder and one microphone.** A talk uses the recorder of ADR
  060 and its rule of one sound at a time, so starting a take silences
  whatever plays.
- **A talk's take has a name of its own**, by its task and its place, so
  a frame's take never replaces one, nor the reverse.
- **The recorder says how a take ended: kept, or cut.** Today both ends
  look alike to the screen.

### 7. When something interrupts

**One rule: a take that neither the learner nor its clock ended is cut.
It is deleted, the page says so, and the same take waits at its full
length.** The takes already kept stay, as long as the process lives.

| What happens | What the learner finds |
|---|---|
| **A call rings** | The take goes on, and the ring is in it. The learner may stop and say it again |
| **The call is answered**, so the phone's screen covers the app | A cut take, on the same step, when they come back |
| **The system silences the microphone with the app in sight**, for a call answered on a headset or another app that records | Cut, from Android 10 on, where the system tells the app that it hears silence. Before Android 10 a second app that records is refused, and a call answered with the app in sight is a known gap |
| **The microphone is busy when *Record* is tapped** | Nothing starts, and the page says that another app or a call has it |
| **The app goes to the background, or the phone is locked** | A cut take. A take that plays stops |
| **The screen would turn off by itself** | It stays on while a take records, and only then |
| **A rotation, a change of theme or of font size** | Nothing: the take goes on. The route tells a new configuration from a leaving with `isChangingConfigurations()` |
| **The permission was never given** | It is asked at the first *Record*. After a yes, the take waits for another tap: the learner was reading a dialog, and their first seconds would be lost. A frame's take starts at once (`FrameVoice.kt:75-82`), and that stands. After a no, the control says why and links to the phone's settings, as in ADR 060 |
| **The permission is taken away during a talk** | If Android ends the process, the talk is lost and its takes are deleted when a talk next opens. If not, the next *Record* finds it missing, as above |
| **Less than 5 MB are free** | The talk does not start, and the page says that the phone has no room. A talk writes 1.1 MB |
| **The disk fills during a take**, or the recorder fails | A cut take |
| **The process dies** | The screen opens again before take 1. Nothing was counted |

### 8. Fewer than 8 talks in 30 days ends it

- **What counts one**: a finished talk, of any task, three takes of 10
  seconds or more. Two on one day count two. A talk left before its end
  counts none. **Silence counts**: nothing listens, so three silent takes
  are a finished talk. Only a microphone that the system silenced, or
  one that gave no sound at all to the recorder, cuts a take.
- **When the 30 days start**: the first time Review draws the button, or
  the first time a talk opens from the end of the reviews, if that comes
  before. The period is the day of that first draw or opening and the 29
  after it, by the phone's calendar: Dec 28 to the end of Jan 26.
- **The owner reads it in Settings**, one line under the theme:
  *Talks finished from Dec 28 to Jan 26: 5. The last one: Jan 19.* It
  counts the talks of those 30 days alone, the last one included, so
  after the last day it no longer changes. With none it ends at the
  *0*, and before the period starts it is not drawn. It is derived on
  read from the stored instants and the phone's calendar.
- **The 8 is not on the screen, and neither is the count anywhere
  else.** No streak, no goal, no reminder and no days away (PRD W10). A
  number to reach would turn the measure into the reason to talk.
- **Under 8, a ticket deletes it all**: the button, the screens, the
  copy, the kept takes and the count, and section 9 is not proposed
  again. **With 8 or more it stays as it is**, and the owner may take up
  section 9. Eight is about two a week. It is a judgment and says that
  the owner uses it, never that they speak better.
- **Whether it works is a question for ADR 067, section 6**: five
  interview answers a month apart, heard by someone else. Its answers
  are unrehearsed, and the learner writes the five questions, so no list
  of them is in the repo. **None of the five may be task 5 or task 6.**
  If one was already answered, it is left out, and all four newer answers
  win by luck 1 time in 16.

**Memory is untouched.** A talk makes no card, no rating and no line of
the review log, and moves no review and no next step.

### The copy

All of it is fixed copy, always in the scaffold language, but the
opening line. *Record*, *Stop*, the denied microphone and its link are
ADR 060's, as they are.

| Where | English | Spanish |
|---|---|---|
| Review, the title | Say it again | Otra vez |
| Review, the line | The same thing, three times. Under 3 minutes of talking. | Lo mismo, tres veces. Menos de 3 minutos hablando. |
| Review, the button; the end of the reviews, the link | Talk about your work | Habla de tu trabajo |
| Before take 1, over the questions | Talk about this: | Habla de esto: |
| Over the opening line | Start like this: | Empieza así: |
| Help | If you go blank, read the next question and answer it. | Si te quedas en blanco, lee la siguiente pregunta y respóndela. |
| Help | Missing a word? Say it in your language and keep going. | ¿Te falta una palabra? Dila en español y sigue. |
| Before take 1 | Nothing is sent. It stays on this phone. | No se envía nada. Se queda en este teléfono. |
| Before take 1, a link | Talk about something else | Hablar de otra cosa |
| Before take 1, a link when a talk is kept | Listen to your last one, from {day} | Escuchar la anterior, del {day} |
| Each take | Take {number} of 3. You have {seconds} seconds. | Toma {number} de 3. Tienes {seconds} segundos. |
| Closing after a kept take | Leave? What you recorded will be deleted. · Leave · Stay | ¿Salir? Se borrará lo que grabaste. · Salir · Quedarme |
| Take 2 | Say the same thing again. The same words are fine. | Di lo mismo otra vez. Puedes usar las mismas palabras. |
| Take 3 | One last time, with nothing to read. | Una última vez, sin nada que leer. |
| Too short | That was under 10 seconds. Say a little more. | Duró menos de 10 segundos. Cuenta un poco más. |
| Cut | That take was cut off, so it wasn't kept. Say it again. | La toma se cortó y no se guardó. Dila otra vez. |
| Busy microphone | A call or another app is using the microphone. Try again when it's free. | Una llamada u otra app está usando el micrófono. Inténtalo cuando quede libre. |
| No room | There's no room on your phone to record. Free up some space and try again. | No hay espacio en tu teléfono para grabar. Libera espacio e inténtalo de nuevo. |
| The end, the title | Listen to both | Escucha las dos |
| The end | Where did you stop to look for a word in the first one? And in the last one? | ¿Dónde te detuviste a buscar una palabra en la primera? ¿Y en la última? |
| The end, the buttons | Play the first one, {length} · Play the last one, {length} | Escuchar la primera, {length} · Escuchar la última, {length} |
| The end | Saying it again usually sounds smoother. Nobody is checking your English here. | Al repetir suele sonar más fluido. Aquí nadie revisa tu inglés. |
| The end | These two stay on this phone until you finish this one again, delete them or sign out. | Estas dos se quedan en este teléfono hasta que termines esta charla otra vez, las borres o salgas de tu cuenta. |
| The end, the way on | Done | Listo |
| The end, a link | Delete both | Borrar las dos |
| The confirmation | You can't get them back. · Delete · Keep them | No se pueden recuperar. · Borrar · Conservarlas |
| Settings | Talks finished from {start} to {end}: {count}. The last one: {day}. | Charlas terminadas del {start} al {end}: {count}. La última: {day}. |
| Settings, with none | Talks finished from {start} to {end}: 0. | Charlas terminadas del {start} al {end}: 0. |

### 9. Proposed, and not decided

**The owner has approved none of these. No ticket opens for any of them
before a new yes and an ADR or an amendment.** They are in the proposal
of #3310, with their costs and the facts about Groq that this ADR did
not check:

| The step | What it would amend |
|---|---|
| The first and the last take leave the phone for a transcript | ADR 060 (*never sent*); ADR 059, A6; this ADR's sections 3 and 5 |
| A summary in Spanish of what was understood, which the learner accepts or not | ADR 062, sections 4 and 5; PRD N5, N6 |
| Another way to say it, by a model, with up to three phrases | the same |
| The checks in code that hold a model's answer back | the same |
| The talk that comes back after seven days, with no help | ADR 068, which has no place for it |
| Speech recognition itself | ADR 067 and ADR 068, which leave it undecided |

**The learner's voice goes nowhere until the owner decides that alone.**

### 10. What is amended

| Where | What changes, for the first version alone |
|---|---|
| ADR 060 | *A take ends at 15 seconds* is a frame's and a text's sentence's. A talk's take lasts 60, 45 or 30, belongs to no frame, and is played at the talk's end. *Never sent* and *deleted at sign-out* stand and bind a talk |
| ADR 063, section 1 | a talk joins the lesson, the review, the reading and the own sentence |
| ADR 067 | option G, an answer said aloud, is taken here, with no judge; so is *an answer to a question, said as practice* of its *Not decided*; section 6: none of its five questions may be task 5 or task 6 |
| ADR 068, section 4 | Review holds the button of a talk under the reviews |
| ADR 068, section 5 | with no word missed and no review due, the end of the reviews holds a last link to a talk, beside its one way on and *Go home* |
| ADR 068, section 6 | Settings holds the line of the finished talks, under the theme |
| PRD | S28 enters; S22, N1, N5, N6 and W6 name the talk |

ADR 059, ADR 062 and PRD W10 stand whole. The web has no talk: ADR 061
already lets a new place for the voice come to the phone alone.

## Considered options

- **Wait for the transcript.** Rejected: whether the owner will talk
  alone to a phone at all is the riskiest guess, and it costs no model
  to find out.
- **Two takes, or free ones.** Rejected: three shorter takes are the
  design that was tested.
- **Shorten the second and third by the first**, three quarters and a
  half of what was said. It keeps the pressure for a learner who stops
  early. Not taken: lengths that change need explaining.
- **A task the learner writes.** Not now: a field to fill is one more
  thing between them and the first word. The six already ask about their
  own work.
- **Notes before the first take**, as the study had. Not now: typing
  notes on a phone is slower than thinking. The questions stay in sight
  in their place.
- **Keep no talk after its end.** Simpler, and it deletes the one fair
  comparison: this month's talk against last month's.
- **Keep every talk.** Rejected: a list to manage, and a voice kept
  longer than anyone will hear it.
- **Keep what a cut take holds**, as a frame's take does. Rejected: a
  take cut at 20 seconds would stand as the first one, and the
  comparison would be false.
- **Hold the screen upright during a take**, in place of letting it
  turn. Rejected: a large screen may ignore it, and the take can go on.
- **Count on the server.** Exact, and it survives a lost phone. Rejected
  for this version: a route and a table to learn one number, and the
  owner approved that nothing leaves the phone.
- **A module of its own, `feature:talk`.** Rejected: Review, which draws
  the button, is in `feature:learning`, and a talk is practice like the
  others. It takes a package there, `talk`.

## Consequences

- **`apps/android` alone changes**, with `packages/catalog`. No route, no
  contract, no migration.
- **Nobody hears the learner's mistakes.** The page says so.
- **The count is one phone's.** A new phone or an uninstall starts it
  again.
- **A take holds what was around it**: other people's voices, a client's
  name. It stays in the app's own directory, out of every backup.
- **Known gaps**: a ring recorded in a take is not detected. Android's
  page says that a call *always receives audio* and does not say what an
  app that is recording gets, so the first slice proves what is recorded
  during an answered call before the talk stands on it.
- **The slices**, one pull request each, in order:
  1. a take states its longest, and the proof of the answered call;
  2. the talk, sections 1 to 4 and 7, with the names of its takes, the
     cut and the file of section 8, so the next task is known and the 30
     days start with it. Its takes are all deleted as the end is left;
  3. the line in Settings;
  4. the kept talk and its deletion, section 5.

## References

- #3310 and its first comment, #1001; ADR 059, 060, 061, 062, 063, 066,
  067 and 068; `docs/PRODUCT_REQUIREMENTS.md`; `CONTEXT.md`.
- `apps/android/core/model/src/main/kotlin/com/emm/mygame/core/model/voice/`;
  `apps/android/core/ui/src/main/kotlin/com/emm/mygame/core/ui/voice/`;
  `apps/android/app/src/main/kotlin/com/emm/mygame/voice/`,
  `navigation/`;
  `apps/android/feature/learning/src/main/kotlin/com/emm/mygame/feature/learning/tab/`.
- Learning, read 2026-12-24 as the table says:
  - de Jong, N., & Perfetti, C. A. (2011). Fluency training in the ESL
    classroom: An experimental study of fluency development and
    proceduralization. *Language Learning, 61*(2), 533–568.
    https://sites.pitt.edu/~perfetti/PDF/de%20Jong%20Language%20Learning.pdf
  - Tran, M. N., & Saito, K. (2021). *Language Teaching Research*.
    https://doi.org/10.1177/1362168821994136. The summary:
    https://discovery.ucl.ac.uk/10156231/1/OASIS_Summary_Tran_and_Saito_2021.pdf.
    The manuscript:
    https://discovery.ucl.ac.uk/10128571/1/LTR2021.pdf
  - Boers, F. (2014). A reappraisal of the 4/3/2 activity. *RELC
    Journal, 45*(3), 221–235.
    https://doi.org/10.1177/0033688214546964
- Android Developers, read 2026-12-24:
  - *Sharing audio input*: from Android 10 a second app that records
    leaves the first with silence, and before it is refused:
    https://developer.android.com/media/platform/sharing-audio-input
  - `AudioRecordingConfiguration.isClientSilenced()`, API 29:
    https://developer.android.com/reference/android/media/AudioRecordingConfiguration
  - `Activity.isChangingConfigurations()`, *often used in `onStop()`*,
    read as a summary of the page:
    https://developer.android.com/reference/android/app/Activity#isChangingConfigurations()
  - *Auto Backup*: on by default, shared preferences included, the
    no-backup directory excluded:
    https://developer.android.com/identity/data/autobackup
  - *Request runtime permissions*: a one-time permission taken back ends
    the process. The page does not say it of the others:
    https://developer.android.com/training/permissions/requesting
