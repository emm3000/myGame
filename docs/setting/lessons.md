# Lessons

Status: proposal. Every fact below is a proposal until the author accepts it; the frames and the es glosses wait on the content review (`docs/research/english-pivot/decisions.md` §3.6). The rules each line relies on are ADR 036's; the Spanish lines a player reads around a lesson are in `packages/catalog/es.json`.

A **lesson** brings a set of new words in, their cards entering at its start (ADR 063, section 4), grouped by a theme, never by a semantic set (§3.2). Each **item** is one word: its lemma, its part of speech, its NGSL 1.2 rank, one US-English example frame, the frame's gapped form for recall, and one gloss per scaffold language (§3.4). The target is American English (ADR 035); S39 serves the `es` gloss only, addressed as tú where a gloss addresses anyone (ADR 036, Consequences).

## The word list

Every rank on this page is the `SFI Rank` of `NGSL_12_stats.csv`, the NGSL 1.2 (Browne, Culligan and Phillips, CC BY-SA 4.0), 2 809 lemmas, downloaded on 2026-11-04 from `https://www.newgeneralservicelist.com/s/NGSL_12_stats.csv` (SHA-256 `2098bab8955a120a9766c6282a51d7d578c6cb0a7d946600d2ffb73ba25a0b44`). The api ships the same list beside the lessons (ADR 036, rule 4; #713).

## Lesson 1

**Theme:** *At home and at work*, es *En casa y en el trabajo*. The five words name the places and things of an ordinary day, where the player lives, studies, works, pays and eats, not five members of one category (§3.2, `decisions.md` §14.1). Lesson 1 is the first of the 16 chrome lessons (ADR 037): its five words are *home*, *school*, *work*, *money* and *food*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| home | noun | 161 | This is my home. | This is my ____. | hogar |
| school | noun | 146 | We're at school. | We're at ____. | escuela |
| work | verb | 67 | They work for us. | They ____ for us. | trabajar |
| money | noun | 201 | I don't have much money. | I don't have much ____. | dinero |
| food | noun | 367 | We have food for you. | We have ____ for you. | comida |

All five lemmas lie within the first 1 000; the highest rank is *food*'s, 367.

- **The frame** writes its lemma in the lemma's own form, never inflected, so the gapped form's answer is the lemma itself and the typed answer is compared against it alone (ADR 036, rule 4). No frame holds another word of the lesson, so neither a recognition nor a gapped frame gives a second answer away. Every other word of a frame is a frame word (`grammar.json`), since no lesson comes before lesson 1: this is ADR 037's frame rule, which the content gate checks. *I don't have much money.* is the one frame kept from the first draft, its negative contracted since (#2038); the other four held words no earlier lesson teaches (*new*, *town*, *walk*, *every*, *day*, *big*, *office*, *buy*, *week*) and were rewritten. The cards keep their word ids.
- **The gloss** of *home* is *hogar*, not *casa*: *casa* is the first gloss of *house* (NGSL 1.2 rank 165), and a recall cued by *casa* would ask for either. *Work* is glossed as the verb, *trabajar*, as its frame uses it.
- **Recognition** shows the lemma and its frame, and offers the five glosses as its choices, ordered as rule 3 orders them. **Recall** shows the gloss and the gapped form, and the player types the lemma (ADR 036, rule 2).
- Every frame has no number and no proper name, so every token is a form of a headword as the NGSL teaching list lemmatizes it (*is* and *are* of *be*, *my* of *I*, *us* of *we*). A contraction is allowed, and a frame or a text contracts every negative that speech contracts (*don't*, *isn't*, *can't*, never *do not* or *cannot*), which the content gate checks: the contraction's stem is a form of its headword (*don* of *do*), its piece (*n't*, *'s*, *'ll*) is one the grammar admits, and a frame's own word is never contracted, since the frame holds it in its own form.

### Every word of every frame

Each word of the five frames, with its NGSL 1.2 rank, the headword its form belongs to, and the lemma whose frame holds it. Every word but the lemmas is a frame word admitted from lesson 1.

| Word | Headword | Rank | Read in |
|---|---|---|---|
| is, are | be | 2 | home, school |
| have | have | 8 | money, food |
| you | you | 10 | food |
| for | for | 12 | work, food |
| they | they | 13 | work |
| not | not | 14 | money |
| we, us | we | 16 | school, work, food |
| this | this | 19 | home |
| I, my | I | 20 | home, money |
| do | do | 21 | money |
| at | at | 23 | school |
| work | work | 67 | work |
| much | much | 91 | money |
| school | school | 146 | school |
| home | home | 161 | home |
| money | money | 201 | money |
| food | food | 367 | food |

### The near-miss against this lesson

Worked against ADR 036, rule 4, each with the NGSL 1.2 list above. *Wok* for *work* (a letter dropped) and *scool* for *school* are near-misses: neither is a headword, and both words have 4 letters or more. *Foot* for *food* (rank 576) and *house* for *home* (rank 165) are headwords, so each is Again with the correct form shown. All five lemmas have 4 letters or more, so every one of them admits a near-miss.

## Lessons 2 to 16

The other fifteen chrome lessons (ADR 037, #741) teach the rest of the closed list of `chrome.md`, 75 words, so the 16 chrome lessons teach its 80 words, lesson 1's five among them. Every lesson teaches 5 card words under one theme, and every theme, which the client shows, uses only frame words and words of the list, and no lesson is a semantic set: the four seasons go to lessons 3, 4, 6 and 8, *material* and *power* to lessons 5 and 7, and the three terrains (*field*, *river*, *hill*) to lessons 11, 9 and 14; the buildings, the three map units (*region*, *area*, *site*) and *start*, *stop* and *end* are spread the same way.

Each frame follows the frame rule as lesson 1's does: its lemma once, in its own form, every other word a frame word or a card word of an earlier lesson (inflected forms included, *homes* in lesson 5, *works* in lesson 8). The order of the lessons is the order that rule allows: *people*, *need* and *go* come in lesson 2 so the later frames can say them. Every frame has no number and no proper name, and contracts its negatives, as lesson 1's does. Every definition uses only frame words and band 1 words and never its own lemma (ADR 037, check 5).

### Lesson 2

**Theme:** *What people need*, es *Lo que la gente necesita*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| town | noun | 364 | We have a school in our town. | We have a school in our ____. | pueblo |
| people | noun | 57 | Many people work at the school. | Many ____ work at the school. | gente |
| need | verb | 90 | We need more food. | We ____ more food. | necesitar |
| go | verb | 31 | Do you go to school? | Do you ____ to school? | ir |
| name | noun | 206 | What's your name? | What's your ____? | nombre |

### Lesson 3

**Theme:** *A job in spring*, es *Un trabajo en primavera*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| job | noun | 231 | I have a job at the school. | I have a ____ at the school. | trabajo |
| pay | noun | 220 | The pay for this work is food. | The ____ for this work is food. | paga |
| day | noun | 85 | We work all day. | We work all ____. | día |
| spring | noun | 1332 | People need work in the spring. | People need work in the ____. | primavera |
| full | adjective | 410 | The school is full. | The school is ____. | lleno |

### Lesson 4

**Theme:** *Summer work*, es *Trabajo de verano*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| farm | noun | 1083 | We have food from the farm. | We have food from the ____. | granja |
| summer | noun | 654 | We have no school in the summer. | We have no school in the ____. | verano |
| come | verb | 65 | Come to my home. | ____ to my home. | venir |
| worker | noun | 673 | She's a worker at the school. | She's a ____ at the school. | trabajador |
| now | adverb | 70 | I need food now. | I need food ____. | ahora |

### Lesson 5

**Theme:** *Build a home*, es *Construir un hogar*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| build | verb | 221 | They'll build homes for the people. | They'll ____ homes for the people. | construir |
| material | noun | 571 | We need material for our homes. | We need ____ for our homes. | material |
| cost | noun | 252 | What's the cost of a home? | What's the ____ of a home? | costo |
| wait | verb | 403 | Wait for me at the farm. | ____ for me at the farm. | esperar |
| year | noun | 58 | I go to school all year. | I go to school all ____. | año |

### Lesson 6

**Theme:** *Read the news*, es *Leer las noticias*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| city | noun | 269 | Many people go to the city for work. | Many people go to the ____ for work. | ciudad |
| news | noun | 546 | Do you have any news from town? | Do you have any ____ from town? | noticias |
| read | verb | 207 | Do you read at home? | Do you ____ at home? | leer |
| fall | noun | 320 | We have more food in the fall. | We have more food in the ____. | otoño |
| hour | noun | 247 | I work for an hour a day. | I work for an ____ a day. | hora |

### Lesson 7

**Theme:** *The team starts today*, es *El equipo empieza hoy*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| power | noun | 331 | We have no power at home. | We have no ____ at home. | energía |
| start | verb | 136 | When do you start work? | When do you ____ work? | empezar |
| team | noun | 407 | We're a team. | We're a ____. | equipo |
| map | noun | 1212 | Do you have a map of the city? | Do you have a ____ of the city? | mapa |
| today | adverb | 246 | We have no school today. | We have no school ____. | hoy |

### Lesson 8

**Theme:** *At the office*, es *En la oficina*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| office | noun | 343 | She works at an office in the city. | She works at an ____ in the city. | oficina |
| hire | verb | 1514 | The farm will hire more people. | The farm will ____ more people. | contratar |
| list | noun | 523 | Is my name on the list? | Is my name on the ____? | lista |
| mayor | noun | 2779 | She's the mayor of our city. | She's the ____ of our city. | alcalde o alcaldesa |
| winter | noun | 1328 | The farm has no work in winter. | The farm has no work in ____. | invierno |

### Lesson 9

**Theme:** *Work by the river*, es *Trabajo junto al río*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| lesson | noun | 1234 | This lesson is about money. | This ____ is about money. | lección |
| earn | verb | 926 | I earn money at the farm. | I ____ money at the farm. | ganar (más formal) |
| river | noun | 1176 | Our town is on a river. | Our town is on a ____. | río |
| ready | adjective | 774 | Is the food ready? | Is the food ____? | listo |
| station | noun | 709 | Many people work at the station. | Many people work at the ____. | estación |

### Lesson 10

**Theme:** *Clean-up day*, es *Día de limpieza*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| clean | verb | 842 | We clean the school after work. | We ____ the school after work. | limpiar |
| waste | noun | 1246 | What do you do with your food waste? | What do you do with your food ____? | residuos |
| truck | noun | 2113 | We go to work in a truck. | We go to work in a ____. | camión |
| level | noun | 262 | What level is your team? | What ____ is your team? | nivel |
| tomorrow | adverb | 726 | The mayor will come tomorrow. | The mayor will come ____. | mañana |

### Lesson 11

**Theme:** *Out in the region*, es *Por la región*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| region | noun | 677 | This region has many farms. | This ____ has many farms. | región |
| field | noun | 540 | People work in the field all day. | People work in the ____ all day. | campo |
| way | noun | 80 | Is this the way to the river? | Is this the ____ to the river? | camino |
| back | adverb | 94 | She's back from the city. | She's ____ from the city. | de vuelta |
| stop | verb | 347 | When do you stop work? | When do you ____ work? | parar |

### Lesson 12

**Theme:** *Words to study*, es *Palabras para estudiar*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| study | verb | 187 | I study at home after school. | I ____ at home after school. | estudiar |
| word | noun | 217 | What's this word? | What's this ____? | palabra |
| top | adjective | 375 | This is the top level. | This is the ____ level. | máximo (parecido a «highest») |
| send | verb | 323 | Send the truck to the farm. | ____ the truck to the farm. | enviar |
| size | noun | 705 | What size is your home? | What ____ is your home? | tamaño |

### Lesson 13

**Theme:** *Goals for the year*, es *Metas para el año*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| goal | noun | 856 | My goal is to work at the office. | My ____ is to work at the office. | meta |
| factory | noun | 1530 | Many people work at the factory. | Many people work at the ____. | fábrica |
| learn | verb | 261 | We learn many words at school. | We ____ many words at school. | aprender |
| call | verb | 105 | Call your team to the farm. | ____ your team to the farm. | llamar |
| end | verb | 152 | When does the lesson end? | When does the lesson ____? | terminar |

### Lesson 14

**Theme:** *Ready for winter*, es *Listos para el invierno*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| skill | noun | 685 | She has the skill for this job. | She has the ____ for this job. | habilidad |
| hill | noun | 1670 | Our home is on a hill. | Our home is on a ____. | colina |
| storage | noun | 2707 | Our storage is full of food. | Our ____ is full of food. | espacio para guardar cosas |
| due | adjective | 574 | The pay is due today. | The pay is ____ today. | que vence (pago o entrega) |
| try | verb | 125 | I'll try to read the map. | I'll ____ to read the map. | intentar |

### Lesson 15

**Theme:** *The next area*, es *La siguiente zona*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| area | noun | 204 | We have no farms in this area. | We have no farms in this ____. | zona |
| review | noun | 730 | We do a review of the lesson after school. | We do a ____ of the lesson after school. | repaso |
| next | adjective | 151 | What's the next lesson? | What's the ____ lesson? | siguiente |
| tip | noun | 1659 | Do you have a tip for me? | Do you have a ____ for me? | consejo |
| free | adjective | 395 | Are you free today? | Are you ____ today? | libre |

### Lesson 16

**Theme:** *The report*, es *El informe*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| report | noun | 166 | I'll read the report at home. | I'll read the ____ at home. | informe |
| site | noun | 494 | We'll build a factory on this site. | We'll build a factory on this ____. | terreno (de una obra) |
| previous | adjective | 922 | My previous home was on a hill. | My ____ home was on a hill. | anterior (más formal) |
| close | verb | 239 | We close the office at the end of the day. | We ____ the office at the end of the day. | cerrar |
| again | adverb | 175 | Try it again. | Try it ____. | otra vez |

### The glosses that leave `chrome.md`'s Spanish column

`chrome.md`'s Spanish column is the chrome's label; a gloss names the word in the sense its frame and definition use, so five differ, for the content review:

- *come* is glossed *venir*; the chrome's *volver* labels *come back*.
- *station* is glossed *estación*, a place for trains and buses; the chrome's *central* labelled *power station*.
- *field* and *hill* are glossed in the singular, *campo* and *colina*, as their frames use them; the terrain labels stay *Campos* and *Colinas*.
- *mayor* is glossed *alcalde o alcaldesa*: the gloss is content, never the chrome, which never names the player with a gendered noun (ADR 040).
- *job* is glossed *trabajo*, which is also the first gloss of the noun *work*; lesson 1 glosses *work* as the verb, *trabajar*, so no card asks for both. The owner decides it on the pull request.

## Lessons 17 to 26

The first band 1 batch (ADR 037, #742), drafted by Claude Sonnet 5.5. Each lesson holds the lowest-ranked untaught card word of band 1 and four more from the 30 lowest-ranked untaught ones, under one theme, never a semantic set. The skill of each follows from its position (ADR 039). Each frame follows the frame rule; the content gate checks order, frames and glosses. The owner reviews the table of each lesson.

### Lesson 17

**Theme:** *Good to know*, es *Es bueno saberlo*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| say | verb | 30 | What does the mayor say? | What does the mayor ____? | decir |
| know | verb | 41 | Do you know this word? | Do you ____ this word? | saber |
| good | adjective | 56 | The pay is good. | The pay is ____. | bueno |
| time | noun | 49 | I have no time today. | I have no ____ today. | tiempo |
| new | adjective | 79 | We have a new mayor. | We have a ____ mayor. | nuevo |

### Lesson 18

**Theme:** *My first day*, es *Mi primer día*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| one | adjective | 35 | I have one job. | I have ____ job. | uno |
| get | verb | 43 | You get food at the school. | You ____ food at the school. | recibir |
| take | verb | 59 | Take the truck to the farm. | ____ the truck to the farm. | llevar |
| first | adjective | 78 | This is my first job. | This is my ____ job. | primero |
| thing | noun | 87 | What's this thing? | What's this ____? | cosa |

### Lesson 19

**Theme:** *A day with children*, es *Un día con niños*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| there | adverb | 40 | The farm is over there. | The farm is over ____. | allí |
| child | noun | 102 | Is your child at school? | Is your ____ at school? | niño o niña (más formal) |
| look | verb | 75 | Look at the map. | ____ at the map. | mirar |
| use | verb | 68 | We use power at the factory. | We ____ power at the factory. | usar |
| last | adjective | 101 | This is the last lesson. | This is the ____ lesson. | último |

### Lesson 20

**Theme:** *Things you like*, es *Cosas que te gustan*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| like | verb | 45 | Do you like your job? | Do you ____ your job? | gustar |
| very | adverb | 63 | The school is very full. | The school is ____ full. | muy |
| make | verb | 48 | We make material at the factory. | We ____ material at the factory. | hacer |
| man | noun | 112 | That man is the mayor. | That ____ is the mayor. | hombre |
| show | verb | 110 | Show me the way. | ____ me the way. | mostrar |

### Lesson 21

**Theme:** *Life in a new place*, es *La vida en un lugar nuevo*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| think | verb | 47 | I think this is the way. | I ____ this is the way. | pensar |
| want | verb | 76 | I want to work at the office. | I ____ to work at the office. | querer |
| life | noun | 111 | Life in the city is good. | ____ in the city is good. | vida |
| place | noun | 114 | This is a good place for a farm. | This is a good ____ for a farm. | lugar |
| only | adverb | 74 | We have only one job. | We have ____ one job. | solo (otra forma de decir «just») |

### Lesson 22

**Theme:** *Fixing a problem*, es *Resolver un problema*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| see | verb | 50 | Can you see the river? | Can you ____ the river? | ver |
| find | verb | 81 | Can you find the office? | Can you ____ the office? | encontrar |
| change | verb | 113 | Can you change this word? | Can you ____ this word? | cambiar |
| problem | noun | 120 | We have a problem at the factory. | We have a ____ at the factory. | problema (más común que «trouble») |
| right | adjective | 92 | Is this the right way? | Is this the ____ way? | correcto |

### Lesson 23

**Theme:** *Write it well*, es *Escríbelo bien*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| well | adverb | 61 | She works well. | She works ____. | bien |
| tell | verb | 103 | Tell me about your job. | ____ me about your job. | contar |
| mean | verb | 95 | What does this word mean? | What does this word ____? | significar |
| write | verb | 121 | Write your name on the list. | ____ your name on the list. | escribir |
| same | adjective | 122 | We have the same job. | We have the ____ job. | mismo |

### Lesson 24

**Theme:** *A lot of time*, es *Mucho tiempo*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| just | adverb | 64 | I just got home from work. | I ____ got home from work. | acabar de |
| how | adverb | 93 | How do you get to the farm? | ____ do you get to the farm? | cómo |
| here | adverb | 98 | Is the mayor here today? | Is the mayor ____ today? | aquí |
| long | adjective | 115 | The day is long. | The day is ____. | largo |
| lot | noun | 123 | We have a lot of food. | We have a ____ of food. | montón |

### Lesson 25

**Theme:** *How do you feel?*, es *¿Cómo te sientes?*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| then | adverb | 71 | Come to the office, then go home. | Come to the office, ____ go home. | luego |
| company | noun | 107 | I work for a company in the city. | I work for a ____ in the city. | empresa |
| give | verb | 77 | We give food to the people. | We ____ food to the people. | dar |
| really | adverb | 104 | Do you really need more food? | Do you ____ need more food? | de verdad |
| feel | verb | 117 | I feel good today. | I ____ good today. | sentirse |

### Lesson 26

**Theme:** *Even more work*, es *Aún más trabajo*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss |
|---|---|---|---|---|---|
| also | adverb | 72 | I also work at the farm. | I ____ work at the farm. | también |
| even | adverb | 96 | Even the mayor works here. | ____ the mayor works here. | incluso |
| before | adverb | 106 | Have you been here before? | Have you been here ____? | antes |
| too | adverb | 118 | The school is too full. | The school is ____ full. | demasiado |
| still | adverb | 119 | Is the school still full? | Is the school ____ full? | todavía |

## Unit lessons

A **unit lesson** teaches 5 multi-word units under one theme, never a semantic set, and no single word (ADR 044). A unit is a phrasal verb of the PHaVE List (Garnier and Schmitt 2015, source `phave`) taught in that list's most frequent sense, a phrase of the PHRASE List (Martinez and Schmitt 2012, source `phrase`) that is not a PHaVE phrasal verb, or a work unit the owner signs (source `work`, ADR 064). The lists are cited as the evidence that each unit is frequent; the lexicon copies no list text, rank, definition or example, and Townword writes every frame, gloss and definition. Every word of a unit is a frame word or a card word an earlier lesson teaches, no two units of a lesson filed as verbs share their verb, whatever list names them, and a unit's definition holds none of its card words. A unit lesson belongs to no band and earns its skill by its position (ADR 039). Through lesson 67 a unit lesson follows each run of four band lessons; from lesson 68 one closes each round of a work lesson, a band lesson and a unit lesson, and teaches the five most frequent ready phrasal verbs that share no verb while five remain (ADR 064). The content gate checks readiness, size, the shared verb, the spacing of at least 2 lessons between unit lessons, the frames and the definitions; the owner reviews the order against the lists.

### Lesson 27

**Theme:** *What's going on?*, es *¿Qué está pasando?*. The first unit lesson, drafted by Claude Opus 5.5 and appended after lesson 26 (#1008). Its units are the most frequent ready ones of each list: the three most frequent ready PHaVE phrasal verbs that share no verb, and the two most frequent ready PHRASE phrases that are not structures of the grammar inventory.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| go on | phave | verb | Things like this go on in many towns. | Things like this ____ ____ in many towns. | pasar | to happen |
| come back | phave | verb | When will the mayor come back from the city? | When will the mayor ____ ____ from the city? | volver (aquí) | to return to a place, said by someone who is there |
| find out | phave | verb | Can you find out what time the office closes? | Can you ____ ____ what time the office closes? | averiguar (preguntando) | to learn something that you did not know, by asking someone or by looking for it |
| such as | phrase | phrase | The town needs workers for places such as the farm and the factory. | The town needs workers for places ____ ____ the farm and the factory. | como por ejemplo | for example |
| I mean | phrase | phrase | She's at the school, I mean, at the office. | She's at the school, ____ ____, at the office. | quiero decir | said when you change what you just said, or say it in a clearer way |

- **Readiness.** *go* is taught by lesson 2, *come* by lesson 4, *back* by lesson 11, *find* by lesson 22 and *mean* by lesson 23; *on*, *out* and *I* are frame words admitted at lesson 1, *such* and *as* at lesson 16.
- **Senses.** *go on* is taught as 'happen', *come back* as 'return to a place' and *find out* as 'learn a fact', each its list's most frequent sense. *I mean* is taught as the marker that corrects or restates what was just said, glossed *quiero decir*, which covers both.
- **Part of speech.** *such as* and *I mean* are filed as `phrase`, since neither is a noun, a verb, an adjective or an adverb on its own.

## Lessons 28 to 47

The first content batch (ADR 049, #1272), drafted by Claude Opus 5.5. It has 16 band 1 lessons and 4 unit lessons. Lessons 28 to 31, 33 to 36, 38 to 41 and 43 to 46 each hold the lowest-ranked untaught card word of band 1, plus four more from the 30 lowest-ranked untaught ones, under one theme. The first of them holds *through* (108). Lessons 32, 37, 42 and 47 are unit lessons, one after every 4 band lessons. Each teaches the most frequent ready units of the PHaVE List (Garnier and Schmitt 2015) and the PHRASE List (Martinez and Schmitt 2012): three phrasal verbs that share no verb, and two phrases. Every lesson asks for school level 1 and takes 300 s, since ADR 049 sizes nothing past lesson 27. Its skill follows from its position in `curriculum.json`.

The batch also gives each of the 55 entries of lessons 17 to 27 one later frame, written for one of the batch's band lessons (ADR 044).

A later frame puts its word in new company: no two frames of one entry share the two words before the gap and the one after it (*in the ____* twice, or *have a ____ of*), which the content gate checks (#2038). No frame or text holds *used to* with a verb, *so* with an adjective or *more* with an adjective: `grammar.json` admits none of these structures, and the gate finds them by pattern, whatever the frame's `noCardSense` names.

- **Readiness.** *point out* is ready from lesson 32, because *point* is taught by lesson 31. *of course* is ready from lesson 32 (*course*, lesson 31), *a little* from lesson 37 (*little*, lesson 31), *a few* from lesson 42 (*few*, lesson 39) and *a number of* from lesson 42 (*number*, lesson 30). *set up* is ready from lesson 47 (*set*, lesson 43), *turn out* from lesson 47 (*turn*, lesson 44) and *in fact* from lesson 47 (*fact*, lesson 45). Every other word of a unit is a frame word or a card word taught by lesson 27 or earlier.
- **Senses.** Each phrasal verb is taught in its PHaVE sense of the highest share: *come up* as *come up with*, 'produce an idea', so its gloss names the *with* every frame holds; *go back*, 'return'; *point out*, 'direct attention to'; *come out*, 'leave a place or appear from it'; *go out*, 'leave home for a social event'; *get out*, 'leave a car'; *come in*, 'enter'; *take on*, 'undertake a task'; *give up*, 'stop doing or having'; *set up*, 'establish'; *turn out*, 'prove to be'; *make up*, 'form the whole of'.
- **Part of speech.** The lexicon's part of speech is one of noun, verb, adjective, adverb or phrase. So the prepositions *through*, *between* and *around*, and the conjunction *while*, are filed as adverbs. The determiners *both*, *another*, *each*, *few* and *every* are filed as adjectives, and the modals *might* and *must* as verbs. The phrases are filed as `phrase`, as in lesson 27.
- **Shared glosses.** *every* is glossed *cada (todos)*, since *each* has *cada* and fits *every*'s frame *I go to school every day.* (#3288). *every* fits no frame of *each*. *little* is glossed *pequeñito* and *small* *pequeño*, so those two cards share no gloss. *might*, *kind* and, in lesson 49, *sort* are glossed with *(otra forma de decir «…»)*, as *only* (lesson 21) is: the word named means the same and is not the answer (#3299).

### Lesson 28

**Theme:** *Finding your way*, es *Encontrar el camino*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| through | adverb | 108 | The truck goes through the city. | The truck goes ____ the city. | a través de | in at one side or end of something and out at the other |
| down | adverb | 109 | Go down the hill to the river. | Go ____ the hill to the river. | abajo | to a lower place |
| between | adverb | 116 | The school is between the farm and the river. | The school is ____ the farm and the river. | entre | with one thing on one side and another thing on the other side |
| leave | verb | 126 | When do you leave the office? | When do you ____ the office? | irse (de un lugar) | to go away from a place |
| off | adverb | 150 | The power is off at the factory. | The power is ____ at the factory. | apagado | not on, because someone or something stopped it |

### Lesson 29

**Theme:** *Meeting new people*, es *Conocer gente nueva*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| great | adjective | 124 | You did a great job today. | You did a ____ job today. | excelente | very good |
| meet | verb | 135 | I want you to meet the mayor. | I want you to ____ the mayor. | conocer | to see and talk with someone for the first time |
| talk | verb | 137 | Can we talk after the lesson? | Can we ____ after the lesson? | hablar | to say things to someone and hear what they say; more common than speak |
| ask | verb | 134 | Ask the mayor about the job. | ____ the mayor about the job. | preguntar | to say something because you want to know the answer |
| help | verb | 133 | Can you help me with this? | Can you ____ me with this? | ayudar | to do some of the work for someone, or give them what they need |

### Lesson 30

**Theme:** *A house of our own*, es *Una casa propia*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| number | noun | 127 | What's the number on the truck? | What's the ____ on the truck? | número | a sign such as 1, 2 or 3, used to say how many, or which one |
| own | adjective | 129 | I want my own home. | I want my ____ home. | propio | that is yours and not other people's |
| house | noun | 165 | Their house is by the river. | Their ____ is by the river. | casa | a building where a family lives |
| live | verb | 153 | Where do you live? | Where do you ____? | vivir | to have your home in a place |
| old | adjective | 144 | This school is very old. | This school is very ____. | viejo | not new; made a long time ago |

### Lesson 31

**Theme:** *A new course*, es *Un curso nuevo*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| both | adjective | 128 | Both of my children go to school. | ____ of my children go to school. | ambos | the 2 of them, one and the other |
| point | verb | 131 | Point to the river on the map. | ____ to the river on the map. | señalar | to show where something is with your hand |
| put | verb | 139 | Put your name on the list. | ____ your name on the list. | poner | to move something to a place |
| course | noun | 164 | The course starts in the fall. | The ____ starts in the fall. | curso | a set of classes about one subject |
| little | adjective | 132 | They live in a little house by the river. | They live in a ____ house by the river. | pequeñito | small, often in a way you like |

### Lesson 32

**Theme:** *Coming up with ideas*, es *Generar ideas*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| come up | phave | verb | Can you come up with a name for the team? | Can you ____ ____ with a name for the team? | idear (le sigue «with») | (followed by with) to think of something new, such as a plan |
| go back | phave | verb | I want to go back to the city. | I want to ____ ____ to the city. | regresar (ahí) | to return to a place where you were before, said by someone who is not there |
| point out | phave | verb | Can you point out the problem? | Can you ____ ____ the problem? | indicar | to tell someone about something they did not see |
| of course | phrase | phrase | Of course you can come with us. | ____ ____ you can come with us. | por supuesto | a way to say yes, or to say that something is clear |
| so that | phrase | phrase | Tell the mayor so that she can help. | Tell the mayor ____ ____ she can help. | para que | a way to say what you want to happen because of what you do |

### Lesson 33

**Theme:** *Part of the family*, es *Parte de la familia*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| part | noun | 130 | This is the best part of the job. | This is the best ____ of the job. | parte | one piece of something, but not the whole of it |
| family | noun | 172 | My family lives in the city. | My ____ lives in the city. | familia | parents and their children |
| woman | noun | 169 | That woman is the new mayor. | That ____ is the new mayor. | mujer | a person who is not a man or a child |
| another | adjective | 140 | We need another worker at the farm. | We need ____ worker at the farm. | otro | one more; a different one |
| world | noun | 156 | This is the best city in the world. | This is the best city in the ____. | mundo | all the countries and all the people |

### Lesson 34

**Theme:** *A question for you*, es *Una pregunta para ti*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| something | noun | 138 | I want to tell you something. | I want to tell you ____. | algo | a thing, when you do not say which one |
| week | noun | 157 | I start a new job next week. | I start a new job next ____. | semana | a time of 7 days |
| late | adjective | 147 | It's late, so I'll go home. | It's ____, so I'll go home. | tarde | near the end of the day or the night |
| why | adverb | 154 | Why do you want this job? | ____ do you want this job? | por qué | for what reason |
| question | noun | 181 | Can I ask you a question? | Can I ask you a ____? | pregunta | what you say when you want to know something |

### Lesson 35

**Theme:** *A different country*, es *Un país diferente*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| become | verb | 141 | He'll become the next mayor. | He'll ____ the next mayor. | llegar a ser | to start to be |
| country | noun | 143 | What country are you from? | What ____ are you from? | país | a land with its own people and government |
| different | adjective | 149 | This city is very different from my town. | This city is very ____ from my town. | diferente | not the same |
| never | adverb | 162 | I have never been to the city. | I have ____ been to the city. | nunca | not at any time |
| always | adverb | 183 | She's always at the office. | She's ____ at the office. | siempre | at all times; every time |

### Lesson 36

**Theme:** *Free time*, es *Tiempo libre*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| interest | noun | 142 | She has no interest in the job. | She has no ____ in the job. | interés | the feeling of wanting to know more about something |
| play | verb | 158 | The children play by the river. | The children ____ by the river. | jugar | to do something because you like it, not for work |
| book | noun | 171 | I want to read this book. | I want to read this ____. | libro | a set of pages with words that you read |
| hear | verb | 178 | Can you hear me? | Can you ____ me? | oír | to know that there is a sound |
| big | adjective | 184 | We need a big truck for this job. | We need a ____ truck for this job. | grande | large; not small |

### Lesson 37

**Theme:** *A night out*, es *Una salida de noche*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| come out | phave | verb | When will she come out of the office? | When will she ____ ____ of the office? | salir (y dejarse ver) | to leave a place and be seen |
| go out | phave | verb | Do you want to go out after the lesson? | Do you want to ____ ____ after the lesson? | salir a divertirse | to leave home to meet people or have a good time |
| get out | phave | verb | Get out of the truck here. | ____ ____ of the truck here. | bajarse | to leave a car |
| a little | phrase | phrase | Can you wait a little longer? | Can you wait ____ ____ longer? | un poquito | a bit; not much, but some |
| as well as | phrase | phrase | She works at the farm as well as the factory. | She works at the farm ____ ____ ____ the factory. | además de | and also |

### Lesson 38

**Theme:** *Small groups*, es *Grupos pequeños*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| each | adjective | 145 | Each of the workers has a job. | ____ of the workers has a job. | cada | every one, seen one by one |
| early | adverb | 197 | I want to go home early today. | I want to go home ____ today. | temprano | before the normal time |
| small | adjective | 186 | We have a small team. | We have a ____ team. | pequeño | not big; more common than little when you only mean size |
| group | noun | 167 | A group of workers is at the station. | A ____ of workers is at the station. | grupo | some people or things together |
| keep | verb | 177 | You can keep the map. | You can ____ the map. | quedarse con | to have something and not give it back |

### Lesson 39

**Theme:** *A good friend*, es *Un buen amigo*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| high | adjective | 148 | The hill is very high. | The hill is very ____. | alto | far up from the ground |
| friend | noun | 208 | She's my best friend. | She's my best ____. | amigo o amiga | a person you know well and like |
| few | adjective | 195 | Few people live here. | ____ people live here. | pocos | not many |
| every | adjective | 180 | I go to school every day. | I go to school ____ day. | cada (todos) | all of a group, with not one left out |
| let | verb | 174 | Let me help you. | ____ me help you. | dejar | to say that someone can do something |

### Lesson 40

**Theme:** *Moving house*, es *La mudanza*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| while | adverb | 155 | I read while I wait. | I read ____ I wait. | mientras | at the same time as |
| move | verb | 200 | We want to move to the city. | We want to ____ to the city. | mudarse | to go to live in a new place |
| bring | verb | 196 | Can you bring food to the farm? | Can you ____ food to the farm? | traer | to come to a place with something |
| around | adverb | 170 | We have farms all around the town. | We have farms all ____ the town. | alrededor de | on every side of something |
| month | noun | 209 | I'll be in the city for a month. | I'll be in the city for a ____. | mes | one of the 12 parts of a year |

### Lesson 41

**Theme:** *An important business*, es *Un negocio importante*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| might | verb | 159 | The mayor might come today. | The mayor ____ come today. | puede que (otra forma de decir «may») | a word that says something is possible but not sure; it means the same as may |
| must | verb | 160 | You must stop here. | You ____ stop here. | tener que (más formal) | to have to do something; stronger than should |
| important | adjective | 190 | This is an important job. | This is an ____ job. | importante | that matters a lot |
| open | adjective | 214 | The office is open today. | The office is ____ today. | abierto | ready for people to come in |
| business | noun | 211 | She has her own business in town. | She has her own ____ in town. | negocio | a company that makes or sells things |

### Lesson 42

**Theme:** *Taking on a new job*, es *Asumir un trabajo nuevo*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| come in | phave | verb | You can come in now. | You can ____ ____ now. | entrar (aquí) | to enter a room or a building, said by someone who is in it |
| take on | phave | verb | I want to take on a bigger job. | I want to ____ ____ a bigger job. | asumir | to agree to do a job or to deal with a problem |
| give up | phave | verb | She doesn't want to give up her job. | She doesn't want to ____ ____ her job. | renunciar a | to stop doing or having something |
| a few | phrase | phrase | I have a few friends in town. | I have ____ ____ friends in town. | unos cuantos | a small number of; some |
| a number of | phrase | phrase | A number of workers came to the office. | ____ ____ ____ workers came to the office. | varios | some; more than 2 |

### Lesson 43

**Theme:** *A new goal*, es *Una meta nueva*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| include | verb | 163 | The pay doesn't include food. | The pay doesn't ____ food. | incluir | to have something as one part of the whole |
| begin | verb | 189 | When does the course begin? | When does the course ____? | comenzar (más formal) | to do the first part of something; less common than start |
| follow | verb | 188 | Follow me to the office. | ____ me to the office. | seguir | to go after someone, or along something such as a road |
| hand | noun | 198 | I have a map in my hand. | I have a map in my ____. | mano | the part of the body at the end of your arm |
| set | verb | 185 | We set a new goal for the year. | We ____ a new goal for the year. | fijar | to decide what something will be |

### Lesson 44

**Theme:** *What's the plan?*, es *¿Cuál es el plan?*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| case | noun | 168 | In that case, we'll wait. | In that ____, we'll wait. | caso | how things are at one time, or for one person |
| run | verb | 192 | The children run to school. | The children ____ to school. | correr | to move fast on your feet |
| government | noun | 216 | The government will build a new station. | The ____ will build a new station. | gobierno | the people who control a country |
| plan | noun | 232 | What's the plan for today? | What's the ____ for today? | plan | an idea of what you will do |
| turn | verb | 194 | Turn here for the farm. | ____ here for the farm. | doblar | to change the way you are going |

### Lesson 45

**Theme:** *Facts and news*, es *Hechos y noticias*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| seem | verb | 173 | It doesn't seem right. | It doesn't ____ right. | parecer (no solo por cómo se ve) | to give you the idea that something is true, not only from how it looks |
| fact | noun | 202 | The fact is, we need more workers. | The ____ is, we need more workers. | hecho | something that is true |
| information | noun | 213 | We need more information about the job. | We need more ____ about the job. | información | facts about something |
| happen | verb | 236 | What will happen to the farm? | What will ____ to the farm? | ocurrir | to take place |
| believe | verb | 225 | I believe you. | I ____ you. | creer | to think that something is true |

### Lesson 46

**Theme:** *At the market*, es *En el mercado*.

| Lemma | Part of speech | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| kind | noun | 176 | What kind of food do you like? | What ____ of food do you like? | tipo (otra forma de decir «sort») | a group of things that are the same in some way; more common than sort |
| market | noun | 219 | We go to the market every week. | We go to the ____ every week. | mercado | a place where people buy and sell things |
| buy | verb | 242 | I want to buy a house. | I want to ____ a house. | comprar | to get something by paying money for it |
| love | verb | 229 | I love this town. | I ____ this town. | encantar | to like something very much |
| away | adverb | 234 | She's away this week. | She's ____ this week. | fuera (de viaje) | not here, but in another place, such as on a trip |

### Lesson 47

**Theme:** *A new team*, es *Un equipo nuevo*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| set up | phave | verb | We want to set up a business in town. | We want to ____ ____ a business in town. | montar | to start something new, such as a company |
| turn out | phave | verb | It might turn out to be a problem. | It might ____ ____ to be a problem. | resultar | to be shown in the end to be something |
| make up | phave | verb | Workers from the city make up most of the team. | Workers from the city ____ ____ most of the team. | formar | to be the parts, or some of the parts, of a whole |
| in fact | phrase | phrase | It isn't a small town; in fact, it's a city. | It isn't a small town; ____ ____, it's a city. | de hecho | a way to say that something is true, often more than you think |
| at all | phrase | phrase | I don't like it at all. | I don't like it ____ ____. | para nada | in any way |

## Lessons 48 to 52

Part 1 of the second content batch (ADR 049, its amendment of 2026-11-25, #2040), drafted by Claude Opus 5.5. It has 4 band 1 lessons and 1 unit lesson. **From lesson 48, band lessons follow NGSL-Spoken 1.2 order** (ADR 037, amended 2026-11-25): each holds the untaught card word of band 1 with the lowest NGSL-Spoken 1.2 rank, plus four more from the 30 untaught ones of lowest spoken rank, under one theme. Band membership stays the NGSL's. The first of them holds *yes* (spoken 56). Lesson 52 is a unit lesson. It teaches PHaVE's three most frequent ready phrasal verbs (Garnier and Schmitt 2015) and the two first ready PHRASE units in ADR 044's order of 2026-11-25: Spoken general stars first, then the fewest Written general stars. Every lesson asks for school level 1 and takes 300 s. Its skill follows from its position in `curriculum.json`.

The part also gives each of the 30 entries of lessons 42 to 47, `word-201` to `word-230`, one later frame, written for one of lessons 48 to 51 (ADR 044).

Each of the 25 entries of lessons 48 to 52, `word-231` to `word-255`, gains one later frame in #3276, drafted by Claude Opus 5.6: lesson 48's are written for lesson 49, lesson 49's for lesson 50, lesson 50's for lesson 51, and those of lessons 51 and 52 for lesson 53 (ADR 044, ADR 049).

- **Readiness.** *end*, *get*, *look*, *see* and *like* are taught by lessons 13, 18, 19, 22 and 20, and *something* by lesson 34. *back* is taught by lesson 11. *up*, *you* and *that* are frame words admitted at lesson 1.
- **Order of the units.** Among the ready untaught PHRASE units marked `* * *` in speech and `X` in writing, *sort of* comes first, and *sort*'s anchor frame already teaches it (lesson 49). So lesson 52 takes the next two, *you see* and *something like that*.
- **Senses.** *end up* is taught in its PHaVE sense, 'finally be in a place or state', *get back* as 'return to a place', and *look up* as 'raise one's eyes', each its list's sense of the highest share. *sort* is taught in *sort of*, the spoken hedge, and *bit* in *a bit of*, 'a small amount'. *quite* is taught with *not*, 'completely'.
- **Part of speech.** *yes*, *yeah*, *sort*, *actually*, *probably*, *quite*, *maybe* and *else* are filed as adverbs. *okay* and *sure* are filed as adjectives, and *anything* as a noun, as *something* is. The PHRASE units are filed as `phrase`, as `word-204` and `word-205` are.
- **Shared glosses.** *bit* has *un poco*, and *a little* (lesson 37) is glossed *un poquito*, since *a bit* fits its frames (#3288). *okay* is glossed *bien (sin problema)*, since *well* (lesson 23) has *bien* and *okay* fits its frames (#3288). *yeah* is glossed *sí (más informal)*, since *yes* has *sí* and fits its frames (#3299).

### Lesson 48

**Theme:** *A school day*, es *Un día de escuela*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| yes | adverb | 228 | 56 | Yes, I'm ready to go. | ____, I'm ready to go. | sí | a word you say when you agree, or when something is true |
| kid | noun | 529 | 180 | How old is your kid? | How old is your ____? | chico o chica | a child, in the way people say it when they talk |
| remember | verb | 351 | 169 | Do you remember my name? | Do you ____ my name? | recordar | to have something in your mind from before, or to bring it back into your mind |
| bit | noun | 352 | 108 | It'll take a bit of time. | It'll take a ____ of time. | un poco | a small amount |
| probably | adverb | 328 | 125 | She'll probably be late. | She'll ____ be late. | probablemente | almost sure to happen or to be true |

### Lesson 49

**Theme:** *A night out*, es *Una salida de noche*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| yeah | adverb | 976 | 68 | Yeah, I know what you mean. | ____, I know what you mean. | sí (más informal) | yes, in the way people say it when they talk |
| sort | adverb | 316 | 94 | I sort of like it. | I ____ of like it. | más o menos (otra forma de decir «kind of») | used before of, to say in some way, but not completely; it means the same as kind of |
| anything | noun | 318 | 130 | You can ask me anything. | You can ask me ____. | cualquier cosa | any thing at all, when it does not matter which one |
| nice | adjective | 506 | 152 | It's nice to meet you. | It's ____ to meet you. | agradable | good, in a way that you like |
| night | noun | 270 | 199 | Where did you go last night? | Where did you go last ____? | noche | the time when it is dark, between the evening and the morning |

### Lesson 50

**Theme:** *Test day*, es *Día de examen*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| actually | adverb | 291 | 97 | I actually like the new job. | I ____ like the new job. | en realidad | in fact; used when something is not what people think |
| okay | adjective | 925 | 111 | Is it okay if I come in? | Is it ____ if I come in? | bien (sin problema) | good enough, or not a problem |
| stuff | noun | 752 | 160 | I have a lot of stuff to do today. | I have a lot of ____ to do today. | cosas (más informal) | things, in the way people say it when they talk |
| test | noun | 332 | 172 | We have a test tomorrow. | We have a ____ tomorrow. | examen | a set of questions to see how much someone knows |
| half | noun | 365 | 205 | Do you want half of it? | Do you want ____ of it? | mitad | one of 2 parts of something that are the same size |

### Lesson 51

**Theme:** *Making plans*, es *Hacer planes*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| quite | adverb | 277 | 122 | The house isn't quite ready. | The house isn't ____ ready. | del todo | in every way; all the way |
| sure | adjective | 279 | 144 | I'm not sure what time it is. | I'm not ____ what time it is. | seguro | knowing that something is true |
| thank | verb | 244 | 158 | Thank you for your help. | ____ you for your help. | dar las gracias | to tell someone that you are happy about what they did for you |
| maybe | adverb | 464 | 170 | I don't know, maybe tomorrow. | I don't know, ____ tomorrow. | quizás | it is possible; it might be true or might happen |
| else | adverb | 466 | 189 | What else do you need? | What ____ do you need? | más | other, or more than what you said |

### Lesson 52

**Theme:** *How was your day?*, es *¿Qué tal tu día?*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| end up | phave | verb | We'll probably end up at the market. | We'll probably ____ ____ at the market. | acabar | to be in a place or a state after other things happen, often when you did not plan it |
| get back | phave | verb | What time did you get back last night? | What time did you ____ ____ last night? | estar de vuelta | to be home again, or at the place you left |
| look up | phave | verb | Can you look up from your book? | Can you ____ ____ from your book? | levantar la vista | to raise your eyes from what you are doing |
| you see | phrase | phrase | It's my first day, you see. | It's my first day, ____ ____. | verás | said when explaining something to someone |
| something like that | phrase | phrase | She works at the station, or something like that. | She works at the station, or ____ ____ ____. | algo así | or a thing close to it, when you are not sure |

## Lessons 53 to 57

Part 2 of the second content batch (ADR 049, its amendment of 2026-11-25, #2041), drafted by Claude Opus 5.5. It has 4 band 1 lessons in NGSL-Spoken 1.2 order and 1 unit lesson, as part 1 has. The heads are *though* (spoken 175), *anyway* (190), *pound* (201) and *issue* (202). Lesson 57 teaches PHaVE's ready phrasal verbs *sit down* (22), *take out* (24) and *come on* (25), and the PHRASE units *and all that* and *a lot*, in ADR 044's order of 2026-11-25. Every lesson asks for school level 1 and takes 300 s. Its skill follows from its position in `curriculum.json`.

The part also gives each of `word-201` to `word-230` its second later frame, written for one of lessons 53 to 56 (ADR 044).

Each of the 25 entries of lessons 53 to 57, `word-256` to `word-280`, gains one later frame in #3277, drafted by Claude Opus 5.6: lesson 53's are written for lesson 54, lesson 54's for lesson 55, lesson 55's for lesson 56, and those of lessons 56 and 57 for lesson 58 (ADR 044, ADR 049).

- **Readiness.** *sit* is taught by lesson 54, *take* by lesson 18, *come* by lesson 4, *down* by lesson 28 and *lot* by lesson 24. *out*, *on*, *and*, *all*, *that* and *a* are frame words admitted at lesson 1.
- **Order of the units.** *get up* (PHaVE 23) waits for the next unit lesson. It is the reverse move of *sit down*, so the two would form a pair whose frames each fill the other's gap (ADR 037, no semantic set). For the same reason, *that sort of thing* waits too. It comes after *and all that* among the ready PHRASE units marked `* * *` in speech and `X` in writing, and it means the same thing. So lesson 57 takes the next unit in order, *a lot* (`* * *` spoken, `*` written).
- **Senses.** *pound* is taught as the American measure of weight, never the British money. *though* is taught as speech puts it, at the end of what is said. *anyway* is taught as 'even so', *pretty* as 'more than a little', and *guess* in *I guess*, 'suppose'. *idea*'s anchor frame, *I have no idea.*, teaches the PHRASE unit *no idea*. *sit down*, *take out* and *come on* are each taught in their PHaVE sense of the highest share: 'move to a sitting position' (100 %), 'remove something from somewhere' (50.5 %) and 'said to encourage someone' (50 %).
- **Part of speech.** *though*, *anyway*, *pretty* and *together* are filed as adverbs, as *while* is. *sorry* and *enough* are filed as adjectives, and *everything* and *somebody* as nouns, as *something* is. *and all that* and *a lot* are filed as `phrase`.
- **Shared glosses.** *morning* is glossed *la mañana*, so it shares no gloss with *tomorrow* (*mañana*). *sit down* shares *sentarse* with *sit* (lesson 54). *sit*'s gap holds one word, so *sit down* cannot fill it, and *sit down*'s gap holds two.

### Lesson 53

**Theme:** *A ride to work*, es *De camino al trabajo*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| though | adverb | 227 | 175 | The pay isn't great, though. | The pay isn't great, ____. | pero | used at the end of what you say, to add something that does not go with what came before |
| bad | adjective | 268 | 206 | The food here isn't bad. | The food here isn't ____. | malo | not good |
| car | noun | 260 | 219 | We can go in my car. | We can go in my ____. | auto | a thing people drive to go from place to place |
| understand | verb | 243 | 230 | I don't understand the question. | I don't ____ the question. | entender | to know what something means |
| minute | noun | 366 | 213 | Can you wait a minute? | Can you wait a ____? | minuto | one of the 60 parts of an hour |

### Lesson 54

**Theme:** *A new class*, es *Una clase nueva*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| anyway | adverb | 893 | 190 | I don't need it, but I'll buy it anyway. | I don't need it, but I'll buy it ____. | de todos modos | even so; when something else is true but it does not change what you do |
| student | noun | 248 | 216 | Are you a student here? | Are you a ____ here? | estudiante | a person who studies at a school |
| everything | noun | 422 | 212 | Is everything okay? | Is ____ okay? | todo | all the things |
| sit | verb | 356 | 220 | Come and sit with us. | Come and ____ with us. | sentarse | to rest your body on something, not standing |
| guess | verb | 901 | 217 | I guess you're right. | I ____ you're right. | suponer | to think something is true when you are not sure; people say it a lot when they talk |

### Lesson 55

**Theme:** *A busy morning*, es *Una mañana ocupada*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| pound | noun | 984 | 201 | I'll take a pound of that. | I'll take a ____ of that. | libra | a measure of weight, used when you buy food and other things |
| morning | noun | 434 | 228 | I'll see you in the morning. | I'll see you in the ____. | la mañana | the early part of the day, before the middle of the day |
| idea | noun | 251 | 233 | I have no idea. | I have no ____. | idea | a plan or a picture in your mind, or what you know |
| sorry | adjective | 765 | 254 | Sorry I'm late. | ____ I'm late. | perdón | a word you say when you feel bad about something you did |
| hard | adjective | 298 | 265 | Was the test hard? | Was the test ____? | difícil | not easy to do |

### Lesson 56

**Theme:** *Working together*, es *Trabajar juntos*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| issue | noun | 218 | 202 | Money is a big issue in this town. | Money is a big ____ in this town. | tema | a problem or subject that people talk about; concern is more for something that you feel may go wrong |
| pretty | adverb | 637 | 235 | The food was pretty good. | The food was ____ good. | bastante | more than a little, but not very |
| somebody | noun | 983 | 236 | Can somebody help me? | Can ____ help me? | alguien (otra forma de decir «someone») | a person, when you do not know or say who; it means the same as someone |
| enough | adjective | 267 | 241 | Do we have enough food? | Do we have ____ food? | suficiente | as much as you need |
| together | adverb | 294 | 270 | We can all go together. | We can all go ____. | juntos | with each other, at the same time and place |

### Lesson 57

**Theme:** *Class starts*, es *Empieza la clase*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| sit down | phave | verb | Come in and sit down. | Come in and ____ ____. | sentarse | to stop standing and rest your body on something |
| take out | phave | verb | Okay, take out your books. | Okay, ____ ____ your books. | sacar | to move something out of the place where it is, such as a box |
| come on | phave | verb | Come on, you can do it! | ____ ____, you can do it! | ¡vamos! (para que alguien se esfuerce o se apure) | said to tell someone to try harder, or to go faster |
| and all that | phrase | phrase | We talked about the kids and all that. | We talked about the kids ____ ____ ____. | y todo eso | and other things of the same kind |
| a lot | phrase | phrase | I go to the market a lot. | I go to the market ____ ____. | mucho | often, or very much |

## Lessons 58 to 62

Part 3 of the second content batch (ADR 049, its amendment of 2026-11-25, #2042), drafted by Claude Opus 5.5. It has 4 band 1 lessons in NGSL-Spoken 1.2 order and 1 unit lesson, as parts 1 and 2 have. The heads are *round* (spoken 207), *whole* (211), *whether* (215) and *whatever* (218). Lesson 62 teaches PHaVE's ready phrasal verbs *get up* (23), *show up* (27) and *work out* (29), and the PHRASE units *or whatever* and *to do with*, in ADR 044's order of 2026-11-25. Every lesson asks for school level 1 and takes 300 s. Its skill follows from its position in `curriculum.json`. No later frame is added: batch 2's own words take theirs in batch 3.

Each of the 25 entries of lessons 58 to 62, `word-281` to `word-305`, gains one later frame in #3278, drafted by Claude Opus 5.6: lesson 58's are written for lesson 59, lesson 59's for lesson 60, lesson 60's for lesson 61, and those of lessons 61 and 62 for lesson 63 (ADR 044, ADR 049).

- **Readiness.** *get* is taught by lesson 18, *show* by lesson 20, *work* by lesson 1 and *whatever* by lesson 61. *up*, *out*, *or*, *to*, *do* and *with* are frame words admitted at lesson 1.
- **Order of the units.** *get up* is the PHaVE item lesson 57 left for this lesson. *go down* (26) is already taught: *down*'s anchor frame is *Go down the hill to the river.* (lesson 28). *take off* (28) waits: its sense of the highest share, 'remove a piece of clothing', needs a word for clothes that no lesson teaches yet. So lesson 62 takes *work out* (29). Among the ready untaught PHRASE units marked `* * *` in speech and `X` in writing, *sort of* is already taught by *sort*'s anchor frame (lesson 49), so lesson 62 takes *or whatever*. *that sort of thing* waits again: it means what *or whatever* means, so the two in one lesson would be a semantic set that fills each other's gap. *last night* is taught by *night*'s anchor frame (lesson 49), so the next unit in order is *to do with* (`* * *` spoken, `*` written).
- **Senses.** *round* is taught as one part of a game, never the British *round* for *around*. *deal* is taught as an agreement (*it's a deal*), *mind* as the verb of *Do you mind if…?*, *whether* as 'if, of 2 things', and *couple* in *a couple of*. *get up*, *show up* and *work out* are each taught in their PHaVE sense of the highest share: 'rise after lying or sitting' (92 %), 'appear at a gathering' (81 %) and 'plan or think about something carefully' (33 %). No other unit's frame leaves a gap that *work out*'s 'exercise' sense fills.
- **Part of speech.** *already*, *far*, *ever*, *whether*, *please*, *ago* and *exactly* are filed as adverbs, as *though* is. *whole* is filed as an adjective, and *nothing* and *whatever* as nouns, as *something* is. *or whatever* and *to do with* are filed as `phrase`.
- **Shared glosses.** *watch* shares *ver* with *see* (lesson 22). *guy* is glossed *tipo* and *kind* (lesson 46) *tipo (otra forma de decir «sort»)*, so the two share no gloss (#3299); *kind* cannot fill *He's a nice ____.* *or whatever* is glossed *o lo que sea*, so its gap holds two words where *whatever*'s holds one.

### Lesson 58

**Theme:** *Watching the game*, es *Viendo el partido*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| round | noun | 519 | 207 | Our team is in the next round! | Our team is in the next ____! | ronda | one part of a game; the teams that win it go on to the next part |
| guy | noun | 701 | 263 | He's a nice guy. | He's a nice ____. | tipo | a man, in the way people say it when they talk |
| watch | verb | 326 | 275 | Do you want to watch the news? | Do you want to ____ the news? | ver | to look at something for a time, to see what happens |
| deal | noun | 321 | 290 | Okay, if you help me, it's a deal. | Okay, if you help me, it's a ____. | trato | a plan that 2 people agree on, where each one does something |
| already | adverb | 302 | 286 | Thanks, but I already have one. | Thanks, but I ____ have one. | ya | before now, or before you think |

### Lesson 59

**Theme:** *A long walk*, es *Una larga caminata*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| whole | adjective | 310 | 211 | The whole town knows about it. | The ____ town knows about it. | entero | all of something, with no part left out |
| walk | verb | 339 | 283 | Do you want to walk to the river? | Do you want to ____ to the river? | caminar | to move on your feet, not fast |
| far | adverb | 245 | 253 | Is the farm far from here? | Is the farm ____ from here? | lejos | a long way from a place |
| couple | noun | 514 | 266 | I'll be back in a couple of days. | I'll be back in a ____ of days. | un par | used before of: 2, or a small number |
| ever | adverb | 317 | 242 | Have you ever been to the city? | Have you ____ been to the city? | alguna vez | at any time |

### Lesson 60

**Theme:** *A room for the night*, es *Un cuarto para la noche*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| whether | adverb | 273 | 215 | I'm not sure whether she's in town. | I'm not sure ____ she's in town. | si (más formal) | used when there are 2 things that could be true, and you do not know which; less common than if |
| room | noun | 254 | 301 | Your room is ready. | Your ____ is ready. | cuarto | a part of a house with walls around it, such as the place where you sleep |
| stay | verb | 345 | 304 | Can you stay for a bit? | Can you ____ for a bit? | quedarse | to not leave a place, or to live in a place for a short time |
| please | adverb | 471 | 298 | Please come in. | ____ come in. | por favor | a word you say when you ask for something, to be nice |
| nothing | noun | 336 | 257 | I have nothing to do today. | I have ____ to do today. | nada | not anything |

### Lesson 61

**Theme:** *Dinner at home*, es *La cena en casa*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| whatever | noun | 675 | 218 | We can do whatever you want. | We can do ____ you want. | lo que sea | anything at all, when it does not matter what |
| eat | verb | 476 | 311 | When do you want to eat? | When do you want to ____? | comer | to take food into your body |
| mind | verb | 341 | 261 | Do you mind if I sit here? | Do you ____ if I sit here? | importar | to feel that something is a problem for you |
| ago | adverb | 372 | 300 | I saw her a week ago. | I saw her a week ____. | hace | before now; used after an amount of time, such as a week |
| exactly | adverb | 670 | 299 | That's exactly what I need. | That's ____ what I need. | exactamente | no more and no less; with nothing different |

### Lesson 62

**Theme:** *An early start*, es *Un comienzo temprano*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| get up | phave | verb | Come on, get up, or you'll be late for school! | Come on, ____ ____, or you'll be late for school! | levantarse | to stand up, or to leave your bed after you sleep |
| work out | phave | verb | We can sit down and work out a plan. | We can sit down and ____ ____ a plan. | elaborar (un plan o un trato; parecido a «figure out» y «put together») | to get each part of something right, such as a plan or a deal, until it is ready; it can mean the same as figure out or put together |
| show up | phave | verb | We waited for her, but she didn't show up at the office. | We waited for her, but she didn't ____ ____ at the office. | aparecer | to come to a place or an event, often when people are not sure you will come |
| or whatever | phrase | phrase | You can bring some food or whatever. | You can bring some food ____ ____. | o lo que sea | or something like that, when it does not matter what |
| to do with | phrase | phrase | What does that have to do with me? | What does that have ____ ____ ____ me? | que ver con | used after have, to say that one thing is about another thing or is part of it |

## Lessons 63 to 67

Part 4 of the second content batch (ADR 049, its amendment of 2026-11-25, #2043), drafted by Claude Opus 5.5. It has 4 band 1 lessons in NGSL-Spoken 1.2 order and 1 unit lesson, as parts 1 to 3 have, and closes batch 2. The heads are *suppose* (spoken 227), *item* (238), *side* (240) and *term* (249). Lesson 67 teaches PHaVE's ready phrasal verbs *pick up* (2), *come down* (31) and *look back* (34), and the PHRASE units *that sort of thing* and *go for*, in ADR 044's order of 2026-11-25. Every lesson asks for school level 1 and takes 300 s. Its skill follows from its position in `curriculum.json`. No later frame is added here: its 25 entries take theirs in round 1, written for lessons 68 and 69 (ADR 064).

- **Readiness.** *pick* is taught by lesson 64, *come* by lesson 4, *down* by lesson 28, *look* by lesson 19, *back* by lesson 11, *sort* by lesson 49, *thing* by lesson 18 and *go* by lesson 2. *up*, *that*, *of* and *for* are frame words admitted at lesson 1.
- **Order of the units.** *pick up* (2) became ready when lesson 64 taught *pick*. *go down* (26) is already taught by *down*'s anchor frame (lesson 28). *take off* (28) still waits for a word for clothes. *go up* (33) waits: *come down* fills any gap its sense of the highest share, 'increase', leaves (*the number will come down*), so the two in one lesson would be a pair of opposites. Among the ready untaught PHRASE units marked `* * *` in speech, *sort of* and *last night* are taught by anchor frames (lesson 49), and *kind of* waits: shipped frames use it in *kind*'s sense, 'type of' (*What kind of food do you like?*), not the list's hedge. So lesson 67 takes *that sort of thing* (`X` written), which waited in lesson 62 beside *or whatever*, and *go for* (`*` written).
- **Senses.** *able* is glossed *poder*, the sense of *be able to*, and *once* is taught as 'one time' (*once a year*). *second* is taught as part of a minute (*Wait a second*), *line* as people waiting (*wait in line*), *either* as *tampoco*, *term* as a word that names a thing, and *answer* and *example* as nouns. *pick up*, *come down* and *look back* are each taught in their PHaVE sense of the highest share: 'get or take someone or something from a place' (70.5 %), 'move from a higher place to a lower one' (32.5 %) and 'think of something past again' (49.5 %). *go for* is taught as 'want', the sense of the list's own example.
- **Part of speech.** *either*, *once*, *until* and *sometimes* are filed as adverbs, as *whether* is. *able* and *clear* are filed as adjectives, and *everybody* as a noun, as *somebody* is. *that sort of thing* and *go for* are filed as `phrase`.
- **Shared glosses.** *suppose* is glossed *suponer (más formal)*, since *guess* (lesson 54) has *suponer* and no frame tells the two apart (#3288). *speak* is glossed *hablar (más formal)*, since *talk* (lesson 29) has *hablar* and each fits the other's frames (#3288).

### Lesson 63

**Theme:** *On the phone*, es *Al teléfono*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| suppose | verb | 610 | 227 | I suppose I can come back tomorrow. | I ____ I can come back tomorrow. | suponer (más formal) | to guess something is true, or to agree when you are not happy about it |
| able | adjective | 271 | 237 | The mayor won't be able to talk to you today. | The mayor won't be ____ to talk to you today. | poder | used after be and before to: to have what you need to do something |
| speak | verb | 284 | 268 | Can I speak to the mayor, please? | Can I ____ to the mayor, please? | hablar (más formal) | to talk to someone, often at work or about something important |
| second | noun | 226 | 260 | Wait a second, she's on her way. | Wait a ____, she's on her way. | segundo | one of the 60 parts of a minute, or a very short time |
| answer | noun | 355 | 302 | I still don't have an answer. | I still don't have an ____. | respuesta | what you say back when someone asks you something |

### Lesson 64

**Theme:** *At the market*, es *En el mercado*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| item | noun | 747 | 238 | Is this item on the list? | Is this ____ on the list? | artículo | one thing in a group or on a list, such as one thing you buy |
| spend | verb | 258 | 303 | How much money did you spend? | How much money did you ____? | gastar | to give money to buy things |
| pick | verb | 583 | 315 | You can pick the one you like. | You can ____ the one you like. | elegir | to take one thing from a group because you want it more than the others |
| line | noun | 274 | 323 | We have to wait in line. | We have to wait in ____. | fila | people who wait one behind another to get or do something |
| either | adverb | 371 | 284 | I don't have any money either. | I don't have any money ____. | tampoco | used after not, to say that the same is true of another person or thing |

### Lesson 65

**Theme:** *Lost on the way*, es *Perdido en el camino*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| side | noun | 276 | 240 | My house is on the other side of the river. | My house is on the other ____ of the river. | lado | one of the 2 parts of a place, such as the land on each part of a road |
| once | adverb | 265 | 289 | I only come this way once a year. | I only come this way ____ a year. | una vez | one time |
| until | adverb | 255 | 319 | Wait here until I come back. | Wait here ____ I come back. | hasta que | up to the time when something happens |
| phone | noun | 479 | 325 | I can't find my phone. | I can't find my ____. | teléfono | a small thing you use to talk to people who are far away |
| sometimes | adverb | 444 | 332 | Sometimes the map isn't right. | ____ the map isn't right. | a veces | at some times, but not always |

### Lesson 66

**Theme:** *In class*, es *En clase*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| term | noun | 280 | 249 | What's the term for a man who works on a farm? | What's the ____ for a man who works on a farm? | término | a word or a group of words that is the name of a thing |
| example | noun | 235 | 295 | Can you give me an example? | Can you give me an ____? | ejemplo | one thing that shows what the others of its kind are like, or how something works |
| clear | adjective | 369 | 310 | The lesson wasn't clear to me. | The lesson wasn't ____ to me. | claro | easy to understand |
| everybody | noun | 933 | 309 | Everybody, sit down, please. | ____, sit down, please. | todos | all the people in a group or a place |
| person | noun | 263 | 287 | She's the best person to ask. | She's the best ____ to ask. | persona | a man, a woman or a child |

### Lesson 67

**Theme:** *A day with the family*, es *Un día en familia*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| pick up | phave | verb | Can you pick up the kids from school? | Can you ____ ____ the kids from school? | pasar a recoger | to stop at a place and take someone or something with you |
| come down | phave | verb | Come down here and help me. | ____ ____ here and help me. | bajar (aquí) | to move from a higher place to a lower one, said by someone who is at the lower one |
| look back | phave | verb | When I look back, I think we had a good life here. | When I ____ ____, I think we had a good life here. | mirar atrás | to remember a time in the past and what it was like |
| that sort of thing | phrase | phrase | We talked about money, school, that sort of thing. | We talked about money, school, ____ ____ ____ ____. | ese tipo de cosas (con «sort») | used at the end of a list, to say there are more like these; less common than the same words with kind |
| go for | phrase | phrase | A day at the river? Yeah, I could go for that. | A day at the river? Yeah, I could ____ ____ that. | tener ganas de | to want something, such as food or a thing to do |

## Lessons 68 to 70

Round 1 of ADR 064 (#2644), drafted by Claude Opus 5.5: a work lesson, a band lesson and a unit lesson, appended at positions 68 to 70. No text: a text closes every second round. Every lesson asks for school level 1 and takes 300 s. Its skill follows from its position in `curriculum.json`. The owner signs the work words and the units by merging the pull request (ADR 064, section 5).

- **Work words.** Lesson 68 teaches five words of a software team's week, each with `source: work`. *deadline*, *bug* and *deploy* are in neither NGSL file, so each is off-list and lists its inflected forms: *deadlines*; *bugs*; *deploys*, *deployed*, *deploying*. *email* (NGSL 1169) and *schedule* (1240) are headwords of band 2, taken ahead of their band; they still count in band 2. The owner named the first three in #2624.
- **Band lesson.** Lesson 69 holds *real*, the head of band 1's window in NGSL-Spoken 1.2 order (spoken 259), and four more of its 30: *reason* (281), *system* (329), *wrong* (343) and *break* (349). *break* is taught as the verb, 'make something stop working', which a later unit lesson's *break down* needs.
- **Readiness.** *take* is taught by lesson 18, *turn* by lesson 44, *look* by lesson 19, *down* by lesson 28, *bring* by lesson 40, *around* by lesson 40 and *open* by lesson 41. *over* and *up* are frame words admitted at lesson 1.
- **Order of the units.** Lesson 70 takes PHaVE's *take over* (37), *turn around* (40), *look down* (42), *bring up* (45) and *open up* (48), the five most frequent ready verbs that stand in no shipped frame or text and share no verb. Passed over, with the reason:
  - *go down* (26): already taught by *down*'s anchor frame, *Go down the hill to the river.* (lesson 28).
  - *take off* (28): its sense of the highest share, 'remove a piece of clothing', still needs a word for clothes that no lesson teaches.
  - *go up* (33): its sense of the highest share, 'increase', stands whole in *number*'s later frame, *The number of people in the town will go up.*; whether that frame teaches it is the review's to judge when its turn comes.
  - *put up* (43): stands around an object in *high*'s later frame, *Put it up high, where the children can't find it.*; the review's to judge first.
  - *bring back* (44): stands around an object in a shipped frame, *I'll bring it back tomorrow.*; the review's to judge first.
  - *take up* (41), *look out* (46) and *bring in* (47): each shares its verb with a unit lesson 70 takes, *take over*, *look down* and *bring up*.
  - *stand up* (30), *go ahead* (32), *wake up* (35), *carry out* (36), *hold up* (38) and *pull out* (39) are not ready: no lesson teaches *stand*, *ahead*, *wake*, *carry*, *hold* or *pull*.
- **Senses.** Each unit is taught in its PHaVE sense of the highest share: *take over*, 'gain control of a task or a job' (96.5 %); *turn around*, 'move so as to face the opposite direction' (67.5 %); *look down*, 'lower your eyes' (92 %); *bring up*, 'raise for discussion' (59.5 %); *open up*, 'make something possible' (42.5 %). *email* is the message, never the verb, and *schedule* the plan of a person's or a team's times.
- **Later frames.** Each of the 25 entries of lessons 63 to 67 gains one later frame, written for lesson 68 when it holds only earlier words, or for lesson 69 when it holds a word of lesson 68. Most are work talk: *Will you be able to deploy it today?*, *We deploy once a week.*, *Pick a time that works for you.*
- **Glosses.** *wrong* is glossed *mal*, the sense of *Something's wrong*; *open up* is glossed *abrir (posibilidades)*, since *abrir* alone names a door. No new entry shares a gloss with another entry.

### Lesson 68

**Theme:** *A busy week at work*, es *Una semana ocupada en el trabajo*. A work lesson.

| Lemma | Part of speech | Source | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| deadline | noun | work, off-list | — | We're not going to make the deadline. | We're not going to make the ____. | fecha límite | the time when a piece of work has to be done |
| bug | noun | work, off-list | — | Sorry, there's a bug, so we need a bit more time. | Sorry, there's a ____, so we need a bit more time. | error | a problem in a computer program that stops it from working the right way |
| deploy | verb | work, off-list | — | We'll deploy the new site tomorrow. | We'll ____ the new site tomorrow. | desplegar | to put a new version of a program where people can use it |
| email | noun | work | 1169 | I'll send you an email. | I'll send you an ____. | correo | a message that you send from one computer to another |
| schedule | noun | work | 1240 | What does your schedule look like tomorrow? | What does your ____ look like tomorrow? | agenda | a plan of the times when things will happen, such as your work in a day |

### Lesson 69

**Theme:** *Something's wrong*, es *Algo anda mal*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| real | adjective | 354 | 259 | Wait, is the bug real? I can't find it. | Wait, is the bug ____? I can't find it. | real | there in fact, and not only in someone's mind |
| reason | noun | 256 | 281 | Is there a reason we can't deploy today? | Is there a ____ we can't deploy today? | razón | why something happens, or why someone does something |
| system | noun | 179 | 329 | The system is down again. | The ____ is down again. | sistema | a group of things, such as computer programs, that work together to do a job |
| wrong | adjective | 575 | 343 | Something's wrong with my email. | Something's ____ with my email. | mal | not right, or not working the way it should |
| break | verb | 368 | 349 | I don't want to break anything. | I don't want to ____ anything. | romper | to make something stop working, or to damage it |

### Lesson 70

**Theme:** *A change at work*, es *Un cambio en el trabajo*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| take over | phave | verb | Can you take over my work while I'm away? | Can you ____ ____ my work while I'm away? | hacerse cargo de (en lugar de otro) | to start to do a job or to be in control of something, in the place of someone else |
| turn around | phave | verb | We're going the wrong way. Let's turn around. | We're going the wrong way. Let's ____ ____. | dar media vuelta | to move so that you face the other way |
| look down | phave | verb | Don't look down at your phone when you talk to people. | Don't ____ ____ at your phone when you talk to people. | mirar hacia abajo | to move your eyes to see what is below you |
| bring up | phave | verb | Can you bring up the deadline at the meeting? | Can you ____ ____ the deadline at the meeting? | plantear | to start to talk about something, such as a problem, so that people think about it |
| open up | phave | verb | This deal could open up a lot of work for us. | This deal could ____ ____ a lot of work for us. | abrir (posibilidades) | to make something possible that was not possible before |

## Lessons 71 to 73

Round 2 of ADR 064 (#2707), drafted by Claude Opus 5.5: a work lesson, a band lesson and a unit lesson, appended at positions 71 to 73, with `text-9`, the first text of the rounds, written for lesson 72. The owner signs the work words and the units by merging the pull request (ADR 064, section 5).

- **Work words.** Lesson 71 teaches five words of a change under review, each with `source: work`: the learner's work names them, and the owner's signature is their evidence. *feedback* and *merge* are in neither NGSL file, so each is off-list. *merge* lists its inflected forms, *merges*, *merged*, *merging*; *feedback* has no plural and lists none. *fix* (NGSL 973) is a headword of band 1, and *approve* (1575) and *update* (1933) of band 2, taken ahead of their order; each still counts in its band.
- **Band lesson.** Lesson 72 holds *obviously*, the head of band 1's window in NGSL-Spoken 1.2 order (spoken 280), and four more of its 30: *yet* (282), *hope* (320), *agree* (350) and *sense* (355).
- **Readiness.** *go* is taught by lesson 2, *take* by lesson 18, *put* by lesson 31, *look* by lesson 19 and *bring* by lesson 40. *up*, *out* and *in* are frame words admitted at lesson 1.
- **Order of the units.** Lesson 73 takes PHaVE's *go up* (33), *take up* (41), *put up* (43), *look out* (46) and *bring in* (47), the five most frequent ready verbs left that share no verb. The ranks and the senses were read on 2026-12-15 in the list its authors publish, outside the repository. Passed over, with the reason:
  - *bring back* (44): *bring*'s later frame, *I'll bring it back tomorrow.*, already teaches it, in its sense of the highest share, 'return something', as *down*'s anchor frame teaches *go down*. *bring in* (47) takes its place.
  - *go down* (26): already taught by *down*'s anchor frame (lesson 28).
  - *take off* (28): still waits for a word for clothes.
  - *stand up* (30), *go ahead* (32), *wake up* (35), *carry out* (36), *hold up* (38) and *pull out* (39) are not ready: no lesson teaches *stand*, *ahead*, *wake*, *carry*, *hold* or *pull*.
- **Two units that stood in shipped frames are taught here.** A frame teaches a unit when it is a frame of one of the unit's own words. *go up* stands in later frames of *number* and *hill*, and *put* and *up* stand in one of *high*, *Put it up high, where the children can't find it.*, where *up* belongs to *up high*. None is a frame of *go* or *put*, so no card has taught either unit.
- **Senses.** Each unit is taught in its PHaVE sense of the highest share: *go up*, a cost or a number that rises; *take up*, what uses time or space; *put up*, a thing placed where people see it; *look out*, eyes turned to what is outside; *bring in*, a thing you have with you when you come.
- **Gap fit of the work words.** *fix*, *merge* and *approve* can share an object, so each frame rules the other two out: *merge* by standing with no object, *fix* by a site that is down, and *approve* by a plan and the other answer to it, *or do they want to change it?* *update* is ruled in by *an* and *feedback* by *some*.
- **Later frames.** Each of the 15 entries of lessons 68 to 70 gains one later frame, written for lesson 71, or for lesson 72 when it holds a word of lesson 71.
- **Glosses.** *yet* is glossed *aún*, since *still* (lesson 26) has *todavía*. *hope* is glossed *esperar (desear)*, since *wait* (lesson 5) has *esperar*, and *bring in* is glossed *traer (al trabajo)*, since *bring* (lesson 40) has *traer* and *bring back* would fit a wider gloss. *go up* is glossed *aumentar*, which names its sense alone, where *subir* would also name moving a thing up. *update* is glossed *novedades*, in the plural, as people ask for one: *¿hay novedades?*

### Lesson 71

**Theme:** *A change under review*, es *Un cambio en revisión*. A work lesson.

| Lemma | Part of speech | Source | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| feedback | noun | work, off-list | — | Can you give me some feedback on my change? | Can you give me some ____ on my change? | comentarios | what someone tells you about your work so you can make it better |
| merge | verb | work, off-list | — | It's a small change. Do I need a review before I merge? | It's a small change. Do I need a review before I ____? | fusionar | to put your change into the team's main version of a program |
| fix | verb | work | 973 | The site's down again. Do you know how to fix it? | The site's down again. Do you know how to ____ it? | arreglar | to make a problem go away, or to make something work again |
| approve | verb | work | 1575 | Did they approve our plan, or do they want to change it? | Did they ____ our plan, or do they want to change it? | aprobar | to say in an official way that a piece of work can go ahead |
| update | noun | work | 1933 | Do you have an update on the bug? | Do you have an ____ on the bug? | novedades | the latest news on how work is going |

### Lesson 72

**Theme:** *In a team meeting*, es *En una reunión del equipo*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| obviously | adverb | 886 | 280 | We obviously can't deploy it with a bug like this. | We ____ can't deploy it with a bug like this. | obviamente | in a way that anyone can see or understand, with no need to say why |
| yet | adverb | 311 | 282 | Why isn't the site ready yet? The deadline is tomorrow. | Why isn't the site ready ____? The deadline is tomorrow. | aún | used after not, to say that something has not happened up to now but probably will |
| agree | verb | 420 | 350 | I agree with you, but we don't have enough time. | I ____ with you, but we don't have enough time. | estar de acuerdo | to think the same thing as another person |
| hope | verb | 250 | 320 | I hope to hear back from you this week. | I ____ to hear back from you this week. | esperar (desear) | to want something to happen and think that it can |
| sense | noun | 412 | 355 | That makes sense. Let's do it. | That makes ____. Let's do it. | sentido | a good reason or a clear meaning; used after make |

### Lesson 73

**Theme:** *Around the office*, es *En la oficina*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| go up | phave | verb | I think our costs will go up next year. | I think our costs will ____ ____ next year. | aumentar | to become higher, as a cost or a number does |
| take up | phave | verb | I don't want to take up too much of your time. | I don't want to ____ ____ too much of your time. | ocupar | to fill an amount of time or space |
| put up | phave | verb | Let's put up the schedule in the office, where everybody can see it. | Let's ____ ____ the schedule in the office, where everybody can see it. | colgar | to place something on a wall or another high place so that people can see it |
| look out | phave | verb | From our office, you can look out at the river. | From our office, you can ____ ____ at the river. | mirar hacia afuera | to turn your eyes to what is outside, from a window or a high place |
| bring in | phave | verb | I'll bring in my own food tomorrow. The food here isn't great. | I'll ____ ____ my own food tomorrow. The food here isn't great. | traer (al trabajo) | to have something with you when you come to a place, such as your office |

## Lessons 74 to 76

Round 3 of ADR 064 (#2748), drafted by Claude Opus 5.5: a work lesson, a band lesson and a unit lesson, appended at positions 74 to 76, around a job interview. No text: `text-9` closed round 2, and a text closes every second round. The owner signs the work words and the units by merging the pull request (ADR 064, section 5).

- **Work words.** Lesson 74 teaches five words of a job interview, each with `source: work`: the learner's work names them, and the owner's signature is their evidence. All five are headwords of band 1 taken ahead of their order, so none is off-list and each still counts in its band: *experience* (NGSL 264), *project* (518), *apply* (611), *challenge* (766) and *interview* (784). *interview*, *experience*, *project* and *challenge* are taught as nouns, never as verbs, and *apply* only as asking for a job.
- **Band lesson.** Lesson 75 holds *cause*, the head of band 1's window in NGSL-Spoken 1.2 order (spoken 296), and four more of its 30: *since* (336), *stand* (356), *process* (358) and *hold* (359). *stand* and *hold* are taught as verbs, and lesson 76's *hold up* needs the second.
- **Readiness.** *hold* is taught by lesson 75, *break* by lesson 69, *down* by lesson 28, *move* by lesson 40, *put* by lesson 31 and *go* by lesson 2. *up*, *on*, *out* and *in* are frame words admitted at lesson 1.
- **Order of the units.** Lesson 76 takes PHaVE's *hold up* (38), *move on* (50), *put out* (51), *go in* (54) and *break down* (55), the five most frequent ready verbs left that share no verb. The ranks and the senses were read on 2026-12-16 in the list its authors publish, outside the repository. Passed over, with the reason:
  - *go down* (26): already taught by *down*'s anchor frame (lesson 28).
  - *take off* (28): still waits for a word for clothes.
  - *stand up* (30): *get up* (lesson 62, *levantarse*, 'to stand up, or to leave your bed') already teaches its sense of the highest share, 'rise after sitting'. Every frame where somebody rises from a seat takes both units, and a frame that rules *get up* out, *for the whole meeting*, teaches 'be standing' instead. *break down* (55) takes its place.
  - *bring back* (44): already taught by *bring*'s later frame, *I'll bring it back tomorrow.*
  - *look around* (52): already taught by *around*'s later frame, *Look around you, the town has changed.*
  - *grow up* (10), *figure out* (21), *go ahead* (32), *wake up* (35), *carry out* (36), *pull out* (39), *check out* (49) and *catch up* (53) are not ready: no lesson teaches *grow*, *figure*, *ahead*, *wake*, *carry*, *pull*, *check* or *catch*.
- **Senses.** Each unit is taught in its PHaVE sense of the highest share: *hold up*, keep a thing high so it can be seen (54 %); *move on*, start something new, such as a job (42 %); *put out*, make something known to the public (47 %); *go in*, enter a place (90 %); *break down*, stop working, as a car does (24 %).
- **Pairs with earlier words and units.** *hold up* against *put up* (*colgar*): nobody hangs a phone on a wall. *move on* against *go on* (*pasar*, to happen): *it was time to go on* does not say that a person left a job. *challenge* against *problem*: people say *I like a challenge*, never *I like a problem*. *cause* against *make*: a change does not *make* a bug. *go in* against *come in* (*entrar (aquí)*): *in there* puts the speaker outside.
- **Later frames.** Each of the 15 entries of lessons 71 to 73 gains one later frame, written for lesson 74, or for lesson 75 when it holds a word of lesson 74.
- **Glosses.** *stand* is glossed *estar de pie*, a state, since *get up* has *levantarse*. *break down* is glossed *averiarse*, since *break* (lesson 69) has *romper*. *hold* is glossed *sostener*, since *keep* (lesson 38) has *quedarse con*. *go in* is glossed *entrar (ahí)*, since *come in* (lesson 42) has *entrar (aquí)*. *move on* is glossed *pasar a otra cosa*, since *go on* has *pasar*.

### Lesson 74

**Theme:** *A job interview*, es *Una entrevista de trabajo*. A work lesson.

| Lemma | Part of speech | Source | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| interview | noun | work | 784 | I have a job interview tomorrow morning. Can you help me get ready? | I have a job ____ tomorrow morning. Can you help me get ready? | entrevista | a meeting where a company finds out if you are right for a job |
| apply | verb | work | 611 | How do I apply for this job? Do I just send an email? | How do I ____ for this job? Do I just send an email? | postularse | (followed by for) to ask for a job in an official way |
| experience | noun | work | 264 | I have a lot of experience with this kind of work. | I have a lot of ____ with this kind of work. | experiencia | what you know from work you have done |
| project | noun | work | 518 | On my last project, I worked with a small team. | On my last ____, I worked with a small team. | proyecto | a piece of work with a goal and an end |
| challenge | noun | work | 766 | It's a hard job, but I like a challenge. | It's a hard job, but I like a ____. | reto | something hard that tests what you can do |

### Lesson 75

**Theme:** *Waiting for an answer*, es *A la espera de una respuesta*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| cause | verb | 319 | 296 | Sorry, did my change cause the bug? | Sorry, did my change ____ the bug? | causar | to be the reason that something happens, often something bad |
| since | adverb | 191 | 336 | We haven't had an update since last week. | We haven't had an update ____ last week. | desde | from a time in the past up to now |
| stand | verb | 309 | 356 | You can sit here. I don't mind, I can stand. | You can sit here. I don't mind, I can ____. | estar de pie | to be on your feet, not sitting |
| process | noun | 286 | 358 | How long does the interview process take? | How long does the interview ____ take? | proceso | the steps you follow, one after another, to get something done |
| hold | verb | 222 | 359 | Can you hold my phone for a second? | Can you ____ my phone for a second? | sostener | to have something in your hand or your arms |

### Lesson 76

**Theme:** *On the day of the interview*, es *El día de la entrevista*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| hold up | phave | verb | I can't see it from here. Can you hold up your phone? | I can't see it from here. Can you ____ ____ your phone? | sostener en alto | to keep something high in your hand so that people can see it |
| move on | phave | verb | I learned a lot at that job, but it was time to move on. | I learned a lot at that job, but it was time to ____ ____. | pasar a otra cosa | to stop what you are doing and start something new |
| put out | phave | verb | Does your company put out a report every year? | Does your company ____ ____ a report every year? | publicar | to make something public, such as news or a report |
| go in | phave | verb | Don't go in yet. They're doing an interview in there. | Don't ____ ____ yet. They're doing an interview in there. | entrar (ahí) | to enter a room or a building, said by someone who is not in it |
| break down | phave | verb | I hope my car doesn't break down on the way to the interview. | I hope my car doesn't ____ ____ on the way to the interview. | averiarse | to stop working, as a car or a machine sometimes does |

## Lessons 77 to 79

Round 4 of ADR 064 (#3275), drafted by Claude Opus 5.6: a work lesson, a band lesson and a unit lesson, appended at positions 77 to 79, around a job offer, with `text-10`, the second text of the rounds, written for lesson 78. The owner signs the work words and the units by merging the pull request (ADR 064, section 5).

- **Work words.** Lesson 77 teaches five words of a job offer, each with `source: work`: the learner's work names them, and the owner's signature is their evidence. All five are headwords, so none is off-list: *offer* (NGSL 237), *decision* (449), *role* (468) and *manager* (661) of band 1, and *salary* (1816) of band 2, taken ahead of its band. Each still counts in its band. *offer* is taught as the noun, never as the verb. *position* (426) was named for this lesson and is out: every frame for a job in a company, *Is the position still open?*, *What position did you apply for?*, takes *role* as well, and a frame with *a high position* takes *salary*. *decision* takes its place.
- **Band lesson.** Lesson 78 holds *rather*, the head of band 1's window in NGSL-Spoken 1.2 order (spoken 305), and four more of its 30: *care* (314), *least* (326), *easy* (345) and *without* (364). *rather* is taught after *would*, *least* after *at*, and *care* as the verb with *about*. Passed over: *someone* (328), which every frame of *somebody* takes, and *lose* (344), whose form *lost* stands in lesson 65's theme while `grammar.json` does not list the verb as irregular.
- **Readiness.** *get* is taught by lesson 18, *keep* by lesson 38, *put* by lesson 31, *go* by lesson 2, *set* by lesson 43, *off* by lesson 28 and *down* by lesson 28. *up* and *out* are frame words admitted at lesson 1.
- **Order of the units.** Lesson 79 takes PHaVE's *get off* (56), *keep up* (57), *put down* (58), *go off* (60) and *set out* (64), the five most frequent ready verbs left that share no verb. The ranks and the senses were read on 2026-12-24 in the list its authors publish, outside the repository. Passed over, with the reason:
  - *turn back* (62): *turn around* (lesson 70, *dar media vuelta*, 'to move so that you face the other way') already teaches its sense of the highest share, 'face the opposite direction'. *We had to turn back* is the list's second sense. *set out* (64) takes its place.
  - *go down* (26): already taught by *down*'s anchor frame (lesson 28).
  - *take off* (28): still waits for a word for clothes.
  - *stand up* (30): already taught by *get up* (lesson 62).
  - *bring back* (44): already taught by *bring*'s later frame.
  - *look around* (52): already taught by *around*'s later frame.
  - *grow up* (10), *figure out* (21), *go ahead* (32), *wake up* (35), *carry out* (36), *pull out* (39), *check out* (49), *catch up* (53), *reach out* (59), *cut off* (61) and *pull up* (63) are not ready: no lesson teaches *grow*, *figure*, *ahead*, *wake*, *carry*, *pull*, *check*, *catch*, *reach* or *cut*.
- **Senses.** Each unit is taught in its PHaVE sense of the highest share: *get off*, leave a train or a bus (54 %); *keep up*, move at the same rate as somebody (46 %); *put down*, place a thing on a flat surface (62 %); *go off*, go somewhere, often for a purpose (44.5 %), not the sound of an alarm; *set out*, start on something with a goal in mind (42.5 %), not the start of a journey.
- **Pairs with earlier words and units.** *role* against *position* and *job*: *position* is out of the lesson, and *What was your job in that project?* is *trabajo*, not *rol*. *salary* against *pay* (*paga*): *pay* takes no *a*, so nobody says *a good pay*. *offer* against *deal* (*trato*): the gap follows *an*. *get off* against *get out* (*bajarse*, of a car): *Which station do I get out at?* is not said. *go off* against *go back* (*regresar (ahí)*): *another meeting* is a new place.
- **Later frames.** Each of the 15 entries of lessons 74 to 76 gains one later frame, written for lesson 77, or for lesson 78 when it holds a word of lesson 77.
- **Glosses.** *get off* is glossed *bajarse (del tren)*, since *get out* (lesson 37) has *bajarse*. *care* is glossed *importar (con «about»)*, since *mind* has *importar*. *rather* is glossed *preferir (con «would»)* and *least* *al menos (con «at»)*, each naming the word it stands with. *manager* is glossed *jefe (de equipo)*: in American usage *my manager* is the person you report to, not the head of a company, and *(de equipo)* tells it from *boss*. *salary* is glossed *sueldo*, since *pay* has *paga*. *put down* is glossed *dejar (sobre algo)*, since *let* has *dejar*, and *go off* *irse (a hacer algo)*, since *leave* has *irse (de un lugar)*.

### Lesson 77

**Theme:** *A job offer*, es *Una oferta de trabajo*. A work lesson.

| Lemma | Part of speech | Source | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| role | noun | work | 468 | What was your role in that project? | What was your ____ in that project? | rol | what someone does on a team or in a piece of work |
| manager | noun | work | 661 | I can't approve that. You'll have to ask my manager. | I can't approve that. You'll have to ask my ____. | jefe (de equipo) | the person at work who tells a team what to do and helps them do it |
| offer | noun | work | 237 | They made me an offer, but I need a day to think about it. | They made me an ____, but I need a day to think about it. | oferta | what a company says it will give you if you work for them |
| salary | noun | work | 1816 | They pay a good salary, but the hours are long. | They pay a good ____, but the hours are long. | sueldo | the money that a company gives you every month or every year for your work |
| decision | noun | work | 449 | I haven't made a decision yet. Can I call you tomorrow? | I haven't made a ____ yet. Can I call you tomorrow? | decisión | what you choose to do after you think about it |

### Lesson 78

**Theme:** *Stay or go?*, es *¿Quedarse o irse?*

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| rather | adverb | 292 | 305 | Would you rather work from home or come to the office? | Would you ____ work from home or come to the office? | preferir (con «would») | used after would, to say that you want one thing more than another |
| least | adverb | 281 | 326 | Can I have at least a day to think about it? | Can I have at ____ a day to think about it? | al menos (con «at») | used after at, to say that a number or an amount could be bigger but not smaller |
| care | verb | 313 | 314 | I don't care about the salary. I just want to like my job. | I don't ____ about the salary. I just want to like my job. | importar (con «about») | (followed by about) to feel that something is important to you |
| easy | adjective | 408 | 345 | It wasn't an easy decision, but I said yes. | It wasn't an ____ decision, but I said yes. | fácil | not hard to do |
| without | adverb | 212 | 364 | We can't start without you. Where are you? | We can't start ____ you. Where are you? | sin | not having someone or something with you |

### Lesson 79

**Theme:** *The first weeks at a new job*, es *Las primeras semanas en un trabajo nuevo*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| get off | phave | verb | Which station do I get off at for the office? | Which station do I ____ ____ at for the office? | bajarse (del tren) | to leave a train or a bus |
| keep up | phave | verb | Wait for me! I can't keep up with you. | Wait for me! I can't ____ ____ with you. | seguir el ritmo | (followed by with) to go as fast as someone or something else does |
| put down | phave | verb | Can you put down that book for a minute and help me? | Can you ____ ____ that book for a minute and help me? | dejar (sobre algo) | to place something that you have in your hands on a table or on the floor |
| go off | phave | verb | You can't go off to another meeting now! We need you here. | You can't ____ ____ to another meeting now! We need you here. | irse (a hacer algo) | to leave for another place, often to do something there |
| set out | phave | verb | Did you do everything you set out to do this year? | Did you do everything you ____ ____ to do this year? | proponerse | to decide on a goal and start working to make it happen |

## Lessons 80 to 82

Round 5 of ADR 064 (#3291), drafted by Claude Opus 5.6: a work lesson, a band lesson and a unit lesson, appended at positions 80 to 82, around planning work. No text: `text-10` closed round 4, and a text closes every second round. The owner signs the work words and the units by merging the pull request (ADR 064, section 5).

- **Work words.** Lesson 80 teaches five words of planning work, each with `source: work`: the learner's work names them, and the owner's signature is their evidence. All five are headwords, so none is off-list: *task* (NGSL 854) and *estimate* (999) of band 1, and *request* (1011), *delay* (1310) and *priority* (1793) of band 2, taken ahead of their band. Each still counts in its band. *estimate*, *delay* and *request* are taught as nouns, never as verbs.
- **Band lesson.** Lesson 81 holds *certainly*, the head of band 1's window in NGSL-Spoken 1.2 order (spoken 306), and four more of its 30: *matter* (317), *water* (346), *door* (353) and *drive* (354). *matter* and *drive* are taught as verbs. Passed over: *perhaps* (312), which every frame of *maybe* takes; *type* (316), which every frame of *kind* takes; and *someone* (328) and *lose* (344), for round 4's reasons.
- **Readiness.** *pay* is taught by lesson 3, *off* by lesson 28, *line* by lesson 64, *take* by lesson 18, *back* by lesson 11, *go* by lesson 2 and *hold* by lesson 75. *up*, *over* and *on* are frame words admitted at lesson 1.
- **Order of the units.** Lesson 82 takes PHaVE's *line up* (71), *take back* (72), *go over* (74), *hold on* (77) and *pay off* (78), the five most frequent ready verbs left that share no verb. The ranks and the senses were read on 2026-12-24 in the list its authors publish, outside the repository. Passed over, with the reason:
  - *turn over* (67): every natural frame of its sense of the highest share, 'hand control to somebody', takes *hand over* as well, two words the learner knows. *pay off* (78) takes its place.
  - *turn up* (70): *show up* (lesson 62, *aparecer*) fits the frames of its sense of the highest share, a thing that is found, *Don't worry, it'll turn up.*
  - *clean up* (65): already taught by *clean*'s later frame, *We need to clean up the river.*
  - *go through* (76) and *hold out* (79): each shares its verb with a unit lesson 82 takes, *go over* and *hold on*.
  - *go down* (26), *take off* (28), *stand up* (30), *bring back* (44), *look around* (52) and *turn back* (62): out for the reasons lessons 77 to 79 give.
  - *cut off* (61), *shut down* (66), *slow down* (68), *wind up* (69), *lay out* (73) and *hang up* (75) are not ready: no lesson teaches *cut*, *shut*, *slow*, *wind*, *lay* or *hang*. Nor are the verbs lessons 77 to 79 list as not ready.
- **Senses.** Each unit is taught in its PHaVE sense of the highest share: *line up*, form a line (75 %); *take back*, take to where it was before (50 %), not regain; *go over*, move towards a place or a person (63 %), not review; *hold on*, not let go (57 %), not wait; *pay off*, pay the whole of what is owed (49 %), not bring a good result (48.5 %).
- **Pairs with earlier words and units.** *task* against *project* and *job*: the frame names the project the task belongs to, and *job* is *trabajo*. *delay* against *wait*: *We can't have another wait* is not said. *estimate* against *guess*: the gap follows *an*. *matter* against *mind* and *care*: neither takes *it* for its subject here. *take back* against *send back* and *bring back*: a phone to be returned *before they close* goes there in somebody's hands, and *bring* is *traer*. *go over* against *come over* and *go back*: the frame asks about a habit of the listener's, where *come over* is a loose fit and its gloss would be *venir*, and *go back* is *regresar (ahí)*. *line up* against *stand up* and *sit down*: the gloss names the line.
- **Later frames.** Each of the 15 entries of lessons 77 to 79 gains one later frame, written for lesson 80, or for lesson 81 when it holds a word of lesson 80.
- **Glosses.** *matter* is glossed *tener importancia*, since *mind* and *care* have *importar*. *delay* is glossed *demora*, the usual word in much of Latin America, where *retraso* is as clear. *certainly* is glossed *sin duda (más formal)*, as *speak* and *suppose* are marked: in speech *definitely* is the more usual word, and no lesson teaches it. *drive* is glossed *manejar*, the Latin American word, not *conducir*. *line up* is glossed *hacer fila*, since *line* has *fila*. *take back* is glossed *llevar de vuelta*, since *go back* has *regresar (ahí)*. *go over* is glossed *ir (a un lugar cercano)*, since *acercarse* reads first as getting closer, *hold on* *agarrarse (de algo)*, since *hold* has *sostener*, and *pay off* *terminar de pagar*, since *pay* has *paga*.

### Lesson 80

**Theme:** *Planning the work*, es *Planificar el trabajo*. A work lesson.

| Lemma | Part of speech | Source | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| task | noun | work | 854 | What's the next task on the list for this project? | What's the next ____ on the list for this project? | tarea | a piece of work that someone has to do, often a small part of a bigger job |
| priority | noun | work | 1793 | This bug is our top priority right now. The report can wait. | This bug is our top ____ right now. The report can wait. | prioridad | the thing that you have to do or deal with before anything else |
| estimate | noun | work | 999 | It's just an estimate, but the work should take about a month. | It's just an ____, but the work should take about a month. | estimación | what you think the time or the cost of something will be, before you know for sure |
| delay | noun | work | 1310 | We can't have another delay. The deadline is tomorrow. | We can't have another ____. The deadline is tomorrow. | demora | a time when something happens later than it should |
| request | noun | work | 1011 | Did they approve your request for a day off? | Did they approve your ____ for a day off? | solicitud | what you say or write when you ask for something, often in an official way |

### Lesson 81

**Theme:** *Somebody at the door*, es *Alguien en la puerta*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| certainly | adverb | 536 | 306 | You can certainly try, but it won't be easy. | You can ____ try, but it won't be easy. | sin duda (más formal) | used to say that you have no doubt about something, more at work than with friends |
| matter | verb | 340 | 317 | It doesn't matter who did it. Let's just fix the problem. | It doesn't ____ who did it. Let's just fix the problem. | tener importancia | to be important, or to make a difference |
| water | noun | 322 | 346 | I'm going to get some water. Do you want some? | I'm going to get some ____. Do you want some? | agua | what people drink most, and what you clean things with |
| door | noun | 490 | 353 | Can you close the door, please? I'm on a call. | Can you close the ____, please? I'm on a call. | puerta | what you open to go in or out of a room, a house or a car |
| drive | verb | 387 | 354 | I don't know how to drive, so I walk to work. | I don't know how to ____, so I walk to work. | manejar | to make a car move and go where you want |

### Lesson 82

**Theme:** *Out of the office*, es *Fuera de la oficina*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| pay off | phave | verb | When we pay off the house, we'll have a lot more money every month. | When we ____ ____ the house, we'll have a lot more money every month. | terminar de pagar | to give all the money that you still have to give for something, such as a house |
| line up | phave | verb | Do we have to line up here, or can we just go in? | Do we have to ____ ____ here, or can we just go in? | hacer fila | to go and stand one behind another to wait for your turn |
| take back | phave | verb | I have to take back this phone before they close. It doesn't work. | I have to ____ ____ this phone before they close. It doesn't work. | llevar de vuelta | to go away from here with a thing or a person, to the place where they were before |
| go over | phave | verb | Do you still go over to her house a lot? | Do you still ____ ____ to her house a lot? | ir (a un lugar cercano) | to cross a room, a street or a town to get to a person or a place |
| hold on | phave | verb | Hold on to my hand. There are a lot of people here. | ____ ____ to my hand. There are a lot of people here. | agarrarse (de algo) | (followed by to) to keep your hand on something or someone and not let go |

## Lessons 83 to 85

Round 6 of ADR 064 (#3298), drafted by Claude Opus 5.6: a work lesson, a band lesson and a unit lesson, appended at positions 83 to 85, around talking a problem through, with `text-11`, the third text of the rounds, written for lesson 84. The owner signs the work words and the units by merging the pull request (ADR 064, section 5).

- **Work words.** Lesson 83 teaches five words for talking a problem through, each with `source: work`: the learner's work names them, and the owner's signature is their evidence. All five are headwords of band 1, so none is off-list: *suggest* (NGSL 329), *explain* (489), *discuss* (605), *opinion* (656) and *solution* (788). Each still counts in its band. *suggest* is taught as putting an idea forward, never as hinting.
- **Band lesson.** Lesson 84 holds *perhaps*, the head of band 1's window in NGSL-Spoken 1.2 order (spoken 312), and four more of its 30: *order* (338), *sound* (340), *train* (371) and *decide* (383). *order* and *sound* are taught as verbs. *perhaps* was passed over in round 5 because *maybe* fits its frames; as head the order now requires it, so its gloss and its definition carry the register, as *speak*'s do, and rule *maybe* out. Passed over: *type* (316), *someone* (328) and *lose* (344), for the reasons rounds 4 and 5 give, and *cut* (360): the unit it would make ready, *cut off* (61), 'remove a part by cutting', has no frame that *take off*, two words the learner knows, does not fit.
- **Readiness.** *go* is taught by lesson 2, *through* and *down* by lesson 28, *break* by lesson 69, *bring* by lesson 40, *build* by lesson 5 and *get* by lesson 18. *up* and *out* are frame words admitted at lesson 1.
- **Order of the units.** Lesson 85 takes PHaVE's *go through* (76), *break up* (80), *bring out* (81), *build up* (84) and *get down* (88), the five most frequent ready verbs left that share no verb. The ranks and the senses were read on 2026-12-24 in the list its authors publish, outside the repository. Passed over, with the reason:
  - *hold out* (79): its sense of the highest share, 'move the hand or a thing in it towards somebody', admits no natural frame of its own. *Hold out your hand. I have something for you.* takes *put out* as well, two words the learner knows, and each frame that shuts *put out* out, *I can't hold out my hand all day*, is built around the gap. *get down* (88) takes its place.
  - *pull back* (82), *hang on* (83), *throw out* (85) and *hang out* (86) are not ready: no lesson teaches *pull*, *hang* or *throw*. Nor are the verbs lessons 77 to 82 list as not ready.
  - *put on* (87) waits for a word for clothes, as *take off* (28) does.
  - *go down* (26), *stand up* (30), *bring back* (44), *look around* (52), *turn back* (62), *clean up* (65), *turn over* (67) and *turn up* (70): out for the reasons lessons 77 to 82 give.
- **Senses.** Each unit is taught in its PHaVE sense of the highest share: *go through*, live something hard (61 %), not cross a place, which *through* teaches; *break up*, end a relationship (59 %), not divide into parts; *bring out*, make a quality show (36 %), not publish or take out of a container; *build up*, grow or make grow little by little (76 %); *get down*, begin to give serious attention to something, with *to* (26 %), not lower the body (22.5 %) or climb down (17.5 %). The *to* after it stands in the frame, outside the gap, and the definition names it, as *keep up*'s names *with*.
- **Pairs with earlier words and units.** *explain* against *show* and *tell*: neither goes before *to me how*, and *say* has *decir*. *suggest* against *say*, *bring up* and *point out*: *What do you say we do about this delay?* is not said, and the gap is one word. *discuss* against *talk about*: the gap is one word. *solution* against *answer*, *idea* and *plan*: neither *idea* nor *plan* goes before *to this problem*; *answer* does, and the gloss, *respuesta* being another word, and the definition, which names it, rule it out. *opinion* against *idea*, *answer* and *feedback*: none of them goes after *In my*; *experience* does, and the gloss and the definition rule it out. *perhaps* against *maybe*: only the register, which the gloss marks and the definition names. *go through* against *go on* and *through*: *go on* takes no object, and the gap is two words. *break up* against *break down* and *end up*: *break down* is said of a car, and *end up* does not stand alone. *bring out* against *take out* and *bring up*: *take out the best in people* is not said, and *bring up* has *plantear*. *build up* against *set up* and *make up*: neither is said of experience. *get down* against *get back*: *Let's get back to business* is said, and the gloss, the definition and *everybody's here* say that the work starts.
- **Later frames.** Each of the 15 entries of lessons 80 to 82 gains one later frame, written for lesson 83, or for lesson 84 when it holds a word of lesson 83.
- **Glosses.** *discuss* is glossed *discutir (un tema)*: alone, *discutir* reads first as arguing. *perhaps* is glossed *tal vez (más formal)*, since *maybe* has *quizás*. *sound* is glossed *sonar (bien o mal)*, and *order* *pedir (comida)*, not *ordenar*, which only some countries say. *go through* is glossed *pasar por (algo difícil)*, since *go on* has *pasar*. *break up* is glossed *separarse (una pareja)*: *terminar* leads to *end it*, two words the learner knows, and *break* has *romper*. *bring out* is glossed *sacar (una cualidad)*, as in *sacar lo mejor de alguien*, since *take out* has *sacar*. *build up* is glossed *acumular (poco a poco)*, and *get down* *ponerse en serio (con algo)*.

### Lesson 83

**Theme:** *Talking it through*, es *Conversarlo a fondo*. A work lesson.

| Lemma | Part of speech | Source | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| explain | verb | work | 489 | Can you explain to me how the new system works? | Can you ____ to me how the new system works? | explicar | to make something clear or easy to understand by saying more about it |
| suggest | verb | work | 329 | What do you suggest we do about this delay? | What do you ____ we do about this delay? | sugerir | to tell people about an idea or a plan that you think they should try |
| discuss | verb | work | 605 | Can we discuss this tomorrow? I'm late for another meeting. | Can we ____ this tomorrow? I'm late for another meeting. | discutir (un tema) | to talk about something with other people, often before you make a decision |
| solution | noun | work | 788 | We need a better solution to this problem. Do you have any ideas? | We need a better ____ to this problem. Do you have any ideas? | solución | what you do to fix a problem or to deal with something hard; an answer is more for a question |
| opinion | noun | work | 656 | In my opinion, we should fix the bug before we deploy. | In my ____, we should fix the bug before we deploy. | opinión | what you think or believe about something, which other people may not agree with |

### Lesson 84

**Theme:** *Making plans*, es *Hacer planes*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| perhaps | adverb | 413 | 312 | Perhaps we should ask the whole team first. | ____ we should ask the whole team first. | tal vez (más formal) | used to say that something may be true or may be a good idea; less common than maybe when people talk |
| decide | verb | 359 | 383 | I can't decide. Can you pick for me? | I can't ____. Can you pick for me? | decidir | to choose one thing or another after you think about it |
| sound | verb | 390 | 340 | We can talk about it tomorrow morning. How does that sound? | We can talk about it tomorrow morning. How does that ____? | sonar (bien o mal) | to seem good, bad or right when you hear or read about it |
| train | noun | 289 | 371 | What time does the next train leave? | What time does the next ____ leave? | tren | something very long that takes a lot of people from one station to another |
| order | verb | 215 | 338 | Are you ready to order, or do you need another minute? | Are you ready to ____, or do you need another minute? | pedir (comida) | to ask for food or for something else that you are going to pay for |

### Lesson 85

**Theme:** *Good times and bad*, es *En las buenas y en las malas*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| go through | phave | verb | Did you go through a hard time when you moved here? | Did you ____ ____ a hard time when you moved here? | pasar por (algo difícil) | to have something hard or bad happen to you for some time |
| break up | phave | verb | People break up all the time. It's hard, but you'll be okay. | People ____ ____ all the time. It's hard, but you'll be okay. | separarse (una pareja) | to stop being together, said of people who were in love |
| bring out | phave | verb | You're a great manager. You really bring out the best in people. | You're a great manager. You really ____ ____ the best in people. | sacar (una cualidad) | to make a quality that is already in a person or a thing easier to see |
| build up | phave | verb | I want to build up some experience before I look for another job. | I want to ____ ____ some experience before I look for another job. | acumular (poco a poco) | to make something grow a little at a time, such as your money or what you know |
| get down | phave | verb | Okay, everybody's here. Let's get down to business. | Okay, everybody's here. Let's ____ ____ to business. | ponerse en serio (con algo) | (followed by to) to start to work on something in a serious way |

## Lessons 86 to 88

Round 7 of ADR 064 (#3305), drafted by Claude Opus 5.6: a work lesson, a band lesson and a unit lesson, appended at positions 86 to 88, around showing your work on a call. No text: `text-11` closed round 6, and a text closes every second round. The owner signs the work words and the units by merging the pull request (ADR 064, section 5).

- **Work words.** Lesson 86 teaches five words for showing work on a call, each with `source: work`: the learner's work names them, and the owner's signature is their evidence. All five are headwords of band 1, so none is off-list: *share* (NGSL 353), *check* (580), *link* (770), *access* (802) and *screen* (957). Each still counts in its band. *share* and *check* are taught as verbs, *link* and *access* as nouns. *finish* and *error* stay out: *end* has *terminar* and *bug* has *error*.
- **Band lesson.** Lesson 87 holds *type*, the head of band 1's window in NGSL-Spoken 1.2 order (spoken 316), and four more of its 30: *under* (327), *paper* (333), *service* (342) and *young* (366). *type* was passed over in rounds 5 and 6 because *kind* fits its frames as a noun; as head the order now requires it, so it is taught as the verb, to write with keys. Passed over, since a taught word says the same: *someone* (328), *concern* (335), *moment* (361), *class* (372), *fine* (376), *support* (377), *finish* (384), *situation* (389) and *involve* (390). *lose* (344) waits for round 4's reason, and for *shop* (388) Americans say *store*.
- **Readiness.** *move* is taught by lesson 40, *call* by lesson 13, *sit* by lesson 54, *turn* and *run* by lesson 44 and *down* by lesson 28. *in*, *out* and *up* are frame words admitted at lesson 1.
- **Order of the units.** Lesson 88 takes PHaVE's *move in* (90), *call out* (92), *sit up* (93), *turn down* (94) and *run out* (103), the five most frequent ready verbs left that share no verb. The ranks and the senses were read on 2026-12-24 in the list its authors publish, outside the repository. Passed over, with the reason:
  - *check out* (49): lesson 86's *check* makes it ready, but *look at* and *try out*, two words each that the learner knows, fit the frames of its one sense, to have a look at something.
  - *come over* (89): already taught by *house*'s frame, *Come over to my house after work.*
  - *start out* (91): *start off* fits its frames.
  - *back up* (95): its sense of the highest share is to move backwards, and *move back* fits its frames.
  - *put back* (96): already taught by *put*'s later frame, *Can you put this back in storage?*
  - *send out* (97): each natural frame of its sense of the highest share, 'send to a number of people', takes a pair of words the learner knows as well: *send off*, *send everybody*, *actually send* or *send around*. Six frames were drafted and marked. *run out* (103) takes its place.
  - *get in* (98): *go in* and *come in* fit its frames, to go inside a place.
  - *set off* (101): *start off* and *go off* fit its frames, to start on a trip.
  - *keep on* (102): it asks for an *-ing* form after it, where *go on* fits.
  - *blow up* (99) and *carry on* (100) are not ready: no lesson teaches *blow* or *carry*.
  - *cut off* (61) is not ready: no lesson teaches *cut*, for round 6's reason. Nor are the verbs lessons 77 to 85 list as not ready.
  - *go down* (26), *take off* (28), *stand up* (30), *bring back* (44), *look around* (52), *turn back* (62), *clean up* (65), *turn over* (67), *turn up* (70), *hold out* (79) and *put on* (87): out for the reasons lessons 77 to 85 give.
- **Senses.** Each unit is taught in its PHaVE sense of the highest share: *move in*, settle in a new home (62.5 %), not close in on somebody; *call out*, say loudly (79 %); *sit up*, go from lying to sitting (93.5 %); *turn down*, refuse (82.5 %), not lower a sound; *run out*, use something until none is left, with *of* (49.5 %), not leave in a hurry (34 %). The *of* after it stands in the frame, outside the gap, and the definition and the gloss name it.
- **Pairs with earlier words and units.** *share* against *show*, *send* and *discuss*: neither *show* nor *send* goes before *the report with*, and *discuss* has *discutir (un tema)*. *check* against *see*, *read*, *ask* and *review*: none of them goes before *with my manager*; *talk* and *speak* do, and the gloss and the definition rule them out. *link* against *answer*, *update* and *map*: none is said *to the meeting*. *access* against *feedback*, *changes* and *power*: *Do you have power to the new system yet?* is not said. *screen* against *phone*, *report* and *list*: each fits, and the gloss and the definition, a part of a phone or a computer, rule them out. *type* against *write*: *write* has *escribir*, and the definition says *not by hand*. *under* against *on*, *in* and *by*: only the gloss and the definition tell them apart. *paper* against *book* and *report*: neither goes after *any* in the singular. *service* against *food*, *work* and *pay*: the frame names the food, and the definition says what people do for you. *young* against *old*, *small* and *little*: *He's still in school* shuts *old* out, and the definition counts years. *move in* against *move here*, *go in*, *come in* and *move on*: the frame names the house, and the definition the life in it. *call out* against *call*, *read out* and *put up*: *call* alone leaves one gap empty, and the *just* before the gap takes the place of an adverb before *call*; the gloss and the definition name a voice that carries. *sit up* against *get up*, *stand up* and *sit down*: *a little* and the bed, in the gloss and in the definition. *turn down* against *give up*, *send back* and *take on*: *give up* has *renunciar a*, and the definition says *no*. *run out* against *get out* and *go out*: *Did we get out of paper?* is not said, and *be out of*, which is, does not go after *Did we*.
- **Later frames.** Each of the 15 entries of lessons 83 to 85 gains one later frame, written for lesson 86.
- **Glosses.** *check* is glossed *verificar*, not *revisar*, which leads to *review*. *type* is glossed *teclear*, since *write* has *escribir*. *link* is glossed *enlace*. *move in* is glossed *instalarse (en una casa nueva)*, since *move* has *mudarse*. *call out* is glossed *decir en voz alta (para que te oigan)*, not *gritar*, which reads as shouting in anger. *sit up* is glossed *incorporarse (en la cama)*, since *sit* and *sit down* have *sentarse*. *turn down* is glossed *rechazar*, and *run out* *quedarse sin (con «of»)*, since *run* has *correr*.

### Lesson 86

**Theme:** *Showing your work*, es *Mostrar tu trabajo*. A work lesson.

| Lemma | Part of speech | Source | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| share | verb | work | 353 | Can you share the report with everybody on the call? | Can you ____ the report with everybody on the call? | compartir | to let other people see, use or have something that you have |
| check | verb | work | 580 | I think we can, but let me check with my manager first. | I think we can, but let me ____ with my manager first. | verificar | to look at something or ask someone, so that you can be sure about it |
| link | noun | work | 770 | Can you send me the link to the meeting? | Can you send me the ____ to the meeting? | enlace | what you open on a phone or a computer to go to a site or to another page |
| access | noun | work | 802 | Do you have access to the new system yet? | Do you have ____ to the new system yet? | acceso | when you are able to get into something, such as a system or a building, and use it |
| screen | noun | work | 957 | Can everybody see my screen? | Can everybody see my ____? | pantalla | the part of a phone or a computer that shows you words and pictures |

### Lesson 87

**Theme:** *Everyday moments*, es *Momentos de todos los días*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| type | verb | 389 | 316 | I can't type and talk at the same time. | I can't ____ and talk at the same time. | teclear | to write with the keys of a phone or a computer, not by hand |
| under | adverb | 193 | 327 | What's that under your car? Is it water? | What's that ____ your car? Is it water? | debajo de | in a lower place than something, with that thing over it |
| paper | noun | 425 | 333 | Do you have any paper? I need to write this down. | Do you have any ____? I need to write this down. | papel | what you write on by hand, and what the pages of a book are made of |
| service | noun | 223 | 342 | The food here is great, but the service is pretty bad. | The food here is great, but the ____ is pretty bad. | servicio | what the people at a place do for you when you eat or buy something there |
| young | adjective | 238 | 366 | He's too young to drive. He's still in school. | He's too ____ to drive. He's still in school. | joven | not old, said of a person who has not lived for many years |

### Lesson 88

**Theme:** *A new place*, es *Un lugar nuevo*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| move in | phave | verb | You got the house? That's great! When do you move in? | You got the house? That's great! When do you ____ ____? | instalarse (en una casa nueva) | to take your things into a new house or another new place and start to live in it |
| call out | phave | verb | Did somebody just call out my name from that car over there? | Did somebody just ____ ____ my name from that car over there? | decir en voz alta (para que te oigan) | to say something in a strong voice, so that people can hear you from far away |
| sit up | phave | verb | Can you sit up a little? I have some water for you. | Can you ____ ____ a little? I have some water for you. | incorporarse (en la cama) | to raise the top half of your body when you are in bed, but not leave the bed |
| turn down | phave | verb | Why did you turn down the offer? It's a great company. | Why did you ____ ____ the offer? It's a great company. | rechazar | to say no to something that someone wants to give you, such as a job |
| run out | phave | verb | Did we run out of paper again? | Did we ____ ____ of paper again? | quedarse sin (con «of») | (followed by of) to use all of something, so that you have no more of it |

## Lessons 89 to 91

Round 8 of ADR 064 (#3311), drafted by Claude Opus 5.6: a work lesson, a band lesson and a unit lesson, appended at positions 89 to 91, around telling what you did, in an interview, about a bug or in a daily, with `text-12`, the fourth text of the rounds, written for lesson 90. The owner signs the work words and the units by merging the pull request (ADR 064, section 5).

- **Work words.** Lesson 89 teaches five words for telling what you did, each with `source: work`: the learner's work names them, and the owner's signature is their evidence. All five are headwords of band 1, so none is off-list: *result* (NGSL 233), *step* (477), *customer* (487), *improve* (508) and *yesterday* (703). Each still counts in its band. *step* and *result* are taught as nouns, *yesterday* as an adverb. *user* stays out, since *customer* says it, and so do *solve*, which *fix* says, and *background*, which *experience* says. *detail* (472) waits: *in more detail* is its natural frame, and nothing tells it from *information* elsewhere.
- **Band lesson.** Lesson 90 holds *someone*, the head of band 1's window in NGSL-Spoken 1.2 order (spoken 328), and four more of its 30: *past* (363), *view* (382), *sell* (395) and *story* (396). *someone* was passed over from round 4 on because *somebody* fits its every frame; as head the order now requires it, so its gloss and its definition name *somebody*, as *sort*'s name *kind*. *past* is taught as the noun of *in the past*, and *view* as what you see from a place. Passed over, since a taught word says the same: *certain*, which *sure* says, and those *Lessons 86 to 88* lists. *lose* and *cut* wait for the reasons rounds 4 and 6 give. *along* would make *come along* (112) ready, but *come up* fits its frames.
- **Readiness.** *make* is taught by lesson 20, *stand* and *hold* by lesson 75, *walk* by lesson 59, *move* by lesson 40 and *back* by lesson 11. *out* and *up* are frame words admitted at lesson 1.
- **Order of the units.** Lesson 91 takes PHaVE's *make out* (104), *stand out* (111), *walk out* (116), *hold back* (118) and *move up* (124), the five most frequent ready verbs left that share no verb. The ranks and the senses were read on 2026-12-24 in the list its authors publish, outside the repository. Passed over, with the reason:
  - *turn off* (106), *write down* (119) and *give back* (128): each already taught by a shipped frame.
  - *bring down* (110): *take down* and *get down* fit its frames.
  - *play out* (113): *turn out* and *work out* fit its frames.
  - *go around* (115): *get around* fits its frames.
  - *get through* (117): *go through* fits its frames.
  - *move back* (120): *go back* fits its frames.
  - *sit back* (122): *sit down* fits its frames.
  - *bring about* (107): it is written more than said.
  - *break out* (114): its sense needs a word such as *fire*, which no lesson teaches.
  - *shut up* (105), *step back* (108), *lay down* (109), *come along* (112), *fill out* (121) and *rule out* (123) are not ready: no earlier lesson teaches *shut*, *lay*, *along*, *fill* or *rule*, and *step* only comes with lesson 89. Once it is taught, *move back* fits the frames of *step back*. Nor are the verbs lessons 77 to 88 list as not ready.
  - The verbs lessons 77 to 88 pass over stay out for the reasons given there.
- **Senses.** Each unit is taught in its PHaVE sense of the highest share: *make out*, see or hear with difficulty (60.5 %); *stand out*, be better than others (60.5 %), not be easy to see (38 %); *walk out*, leave suddenly or angrily (81.5 %); *hold back*, decide not to do or say something (23.5 %), not keep somebody from their full potential (21 %); *move up*, get a better position (47 %), not go to a higher place (22.5 %).
- **Pairs with earlier words and units.** *yesterday* against *today* and *before*: *today* is in the frame, and the definition names the day before it. *step* against *task*, *round* and *part*: *task* is not said *after this interview*, and the definition names a part of a process. *result* against *problem* and *answer*: both fit, and the definition says what happens in the end. *customer* against *friend*, *manager* and *student*: only the gloss and the definition, a person who buys, tell them apart. *improve* against *fix*, *change* and *update*: the definition says *better, even when nothing is wrong with it*. *someone* against *somebody*: each says the same, so the gloss and the definition of each name the other (#3315). *story* against *book*, *idea* and *news*: none is told again. *past* against *morning* and *summer*: only the gloss and the definition. *sell* against *use*, *keep* and *give*: the definition says *if they pay you*. *view* against *map* and *side*: neither goes before *of the river from our office*. *make out* against *find out*, *work out*, *read out* and an adverb with *see* or *hear*: *really* takes the adverb's place before the gap, and the gloss and the definition name the difficulty. *stand out* against *do well*, *show up* and *come out*: *They all did well* shuts *do well* out, and the definition says *better than the others*. *walk out* against *get out*, *go out* and *run out*: *just* takes the adverb's place, and the gloss and the definition give the reason for leaving. *hold back* against *hold on*, *go back* and *give up*: the gloss and the definition name what is not said or done. *move up* against *go up*, *move on* and *move in*: *go up* has *aumentar*, and *to manager* and the definition name the job.
- **Later frames.** Each of the 15 entries of lessons 86 to 88 gains one later frame, written for lesson 89.
- **Glosses.** *someone* is glossed *alguien (otra forma de decir «somebody»)*, and *somebody* (lesson 56) *alguien (otra forma de decir «someone»)*: the word named means the same and is not the answer (#3315). *make out* is glossed *distinguir (ver u oír con dificultad)*, since *see* has *ver* and *hear* has *oír*. *stand out* is glossed *destacarse*. *walk out* is glossed *salirse (por enojo)*, since *leave* has *irse (de un lugar)*. *hold back* is glossed *contenerse (de decir o hacer algo)*, and *move up* *ascender (en el trabajo)*, since *go up* has *aumentar*.

### Lesson 89

**Theme:** *Telling what you did*, es *Contar lo que hiciste*. A work lesson.

| Lemma | Part of speech | Source | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| yesterday | adverb | work | 703 | Yesterday I fixed the bug, and today I'm working on the report. | ____ I fixed the bug, and today I'm working on the report. | ayer | the day before today |
| step | noun | work | 477 | What's the next step after this interview? | What's the next ____ after this interview? | paso | one part of a process, or one thing that you do to get to a goal |
| result | noun | work | 233 | We tried a different solution, but the result was the same. | We tried a different solution, but the ____ was the same. | resultado | what happens in the end because of something that was done |
| customer | noun | work | 487 | We got another email from a customer about the same bug. | We got another email from a ____ about the same bug. | cliente | a person who buys something from a company |
| improve | verb | work | 508 | How did you improve the process at your last company? | How did you ____ the process at your last company? | mejorar | to make something better, even when nothing is wrong with it |

### Lesson 90

**Theme:** *People and stories*, es *Gente e historias*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| someone | noun | 439 | 328 | I know someone who works at that company. | I know ____ who works at that company. | alguien (otra forma de decir «somebody») | a person, when you do not know or say who; it means the same as somebody |
| story | noun | 306 | 396 | I love that story. Can you tell it again? | I love that ____. Can you tell it again? | historia | what you tell people about things that happened, which may be true or not |
| past | noun | 330 | 363 | Have you done this kind of work in the past? | Have you done this kind of work in the ____? | pasado | the time before now |
| sell | verb | 418 | 395 | Are you going to sell your old phone, or can I have it? | Are you going to ____ your old phone, or can I have it? | vender | to let someone have something that is yours if they pay you for it |
| view | noun | 293 | 382 | There's a great view of the river from our office. | There's a great ____ of the river from our office. | vista | all that you can see when you look out from a place |

### Lesson 91

**Theme:** *A better job*, es *Un trabajo mejor*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| make out | phave | verb | I can't really make out the words on the screen from here. | I can't really ____ ____ the words on the screen from here. | distinguir (ver u oír con dificultad) | to see or hear something that is hard to see or hear, such as words that are too small or too far away |
| stand out | phave | verb | They all did well in the interview, but did any of them stand out? | They all did well in the interview, but did any of them ____ ____? | destacarse | to be better than the others in a group, in a way that people can see |
| walk out | phave | verb | You can't just walk out of a meeting every time somebody doesn't agree with you. | You can't just ____ ____ of a meeting every time somebody doesn't agree with you. | salirse (por enojo) | to leave a place or a meeting suddenly, before it ends, because of something you do not like |
| hold back | phave | verb | Tell me what you really think of my idea. Don't hold back. | Tell me what you really think of my idea. Don't ____ ____. | contenerse (de decir o hacer algo) | to decide not to say or do something that you want to say or do |
| move up | phave | verb | How long did it take you to move up to manager? | How long did it take you to ____ ____ to manager? | ascender (en el trabajo) | to get a better or more important job in the same company |

## Lessons 92 to 94

Round 9 of ADR 064 (#3329), drafted by Claude Opus 5.6: a work lesson, a band lesson and a unit lesson, appended at positions 92 to 94, around explaining a change, a bug or yourself, for the tasks of ADR 071. No text: `text-12` closed round 8, and a text closes every second round. The owner signs the work words and the units by merging the pull request (ADR 064, section 5).

- **Work words.** Lesson 92 teaches five words for explaining a change, each with `source: work`: the learner's work names them, and the owner's signature is their evidence. All five are headwords of band 1, so none is off-list: *almost* (NGSL 307), *expect* (314), *add* (414), *instead* (553) and *affect* (639). Each still counts in its band. *main* (453) waits: it is as right as *top* in *top*'s shipped frame *My top goal this year is to read more.*, and *top*'s definition let it in until this round. *instead* takes its place. *finish*, *difficult*, *create* and *solve* stay out, since *end*, *hard*, *make* and *build*, and *fix* say them.
- **Band lesson.** Lesson 93 holds *state*, the head of band 1's window in NGSL-Spoken 1.2 order (spoken 331), and four more of its 30: *teacher* (368), *figure* (400), *wonder* (402) and *usually* (404). *state* is taught as a part of a country, *figure* as the noun, a number in a report, and *wonder* as asking yourself. Passed over: *program* (347), *parent* (348) and *head* (378), which the round did not need, and those *Lessons 86 to 88* and *Lessons 89 to 91* list.
- **Readiness.** *figure* is taught by lesson 93, *pick* by lesson 64, *take* by lesson 18, *down* by lesson 28, *move* by lesson 40 and *follow* by lesson 43. *out* and *up* are frame words admitted at lesson 1.
- **Order of the units.** Lesson 94 takes PHaVE's *figure out* (21), *pick out* (125), *take down* (126), *move out* (131) and *follow up* (137). The ranks and the senses were read on 2026-12-24 in the list its authors publish, outside the repository. Passed over, with the reason:
  - *get on* (127): *go on* and *move on* fit its frames, to continue with something.
  - *hand over* (129): *give back*, *give up* and *put down* fit its frames.
  - *come off* (132): *come out* fits its frames.
  - *take in* (134): it shares its verb with *take down*.
  - *set down* (135): *put down* fits its frames.
  - *sort out* (136): *work out* fits its frames.
  - *sum up* (130) and *pass on* (133) are not ready: no lesson teaches *sum* or *pass*.
  - The verbs lessons 77 to 91 pass over stay out for the reasons given there.
- **Senses.** Each unit is taught in its PHaVE sense of the highest share: *figure out*, come to understand (100 %); *pick out*, choose among several (71.5 %), not notice in a group (19 %); *take down*, remove what was put up (38.5 %), not destroy (27.5 %); *move out*, leave the home you live in for good (94.5 %); *follow up*, do something more about an earlier step (48.5 %), not look for more information (45.5 %).
- **Four shipped cards changed.** *figure out* fits frames of *find out* (`word-128`) and *work out* (`word-302`), and neither cue ruled it out. *find out* is now *averiguar (preguntando)*, and its definition ends *by asking someone or by looking for it*. *work out* is now *elaborar (un plan o un trato; parecido a «figure out» y «put together»)*, and its definition ends *it can mean the same as figure out or put together*. *figure out*'s definition names *work out* in turn. *region* (lesson 11) is now *a large area of a country, often with more than one state in it*, since *state* fits *Which region are you from?*, and *top*'s (lesson 12) now ends *main can mean the same*. The frames of the four are unchanged, and so are the glosses of *region* and *top*.
- **Pairs with earlier words and units.** *almost* against *about*, *not* and *probably*: *about all of our customers* is not said, and the gloss and the definition rule out the rest. *expect* against *want*, *need*, *hope* and *wait*: *hope* and *wait* do not go before *so many people to use*, and *want* and *need* are ruled out by the gloss and the definition. *add* against *include*, *write* and *put*: none goes before *another step to the process*. *instead* against *again*, *too* and *anyway*: only the gloss and the definition. *affect* against *change*, *help* and *cause*: a bug does not change a customer, and the gloss and the definition rule out the rest. *state* against *city*, *country* and *region*: the definition names a part of a country with its own government, and *region*'s names the states in it. *teacher* against *friend* and *manager*: only the gloss and the definition. *figure* against *number* and *estimate*: *number* is named in the gloss and in the definition. *wonder* against *know*, *ask* and *guess*: the question after it shuts *know* out. *usually* against *always*, *sometimes* and *probably*: *but today I'm driving*, and the definition says *most of the time*. *figure out* against *find out*, *work out* and *really understand*: the gloss and the definition name the thinking, the definition names *work out*, and *ever* takes the adverb's place. *pick out* against *pick up*, *take out* and *just buy*: *really* takes the adverb's place, and the definition says *choose*. *take down* against *put up*, *take out* and *take back*: the gloss is *descolgar*, and the definition names the wall. *move out* against *get out*, *go out*, *walk out* and *move away*: the *of* after it shuts *move away* out, and the gloss and the definition name the home. *follow up* against *sit down*, *talk again*, *follow through* and *check up*: the first two are not said *on that email*, *follow through* is to finish what you promised, and *check up* is to see how something is going, where the definition names the next thing to do.
- **Later frames.** Each of the 15 entries of lessons 89 to 91 gains one later frame, written for lesson 92.
- **Glosses.** *expect* is glossed *esperar (creer que algo pasará)*, since *wait* has *esperar* and *hope* *esperar (desear)*. *instead* is glossed *en vez de eso*. *state* is glossed *estado (parte de un país)*, and *figure* *cifra (menos común que «number»)*. *figure out* is glossed *llegar a entender (después de pensarlo)*, since *understand* has *entender*. *pick out* is glossed *escoger (entre varios)*, since *pick* has *elegir*. *take down* is glossed *descolgar*, as *put up* has *colgar*. *move out* is glossed *irse de la casa (para vivir en otra)*, since *leave* has *irse (de un lugar)*, and *follow up* *dar seguimiento (a algo)*.

### Lesson 92

**Theme:** *Explaining a change*, es *Explicar un cambio*. A work lesson.

| Lemma | Part of speech | Source | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| almost | adverb | work | 307 | Almost all of our customers use the new system now. | ____ all of our customers use the new system now. | casi | not completely, but very close to it |
| expect | verb | work | 314 | We didn't expect so many people to use the site on the first day. | We didn't ____ so many people to use the site on the first day. | esperar (creer que algo pasará) | to believe that something is going to happen, before it does |
| add | verb | work | 414 | Why did you add another step to the process? | Why did you ____ another step to the process? | agregar | to put something new together with what is already there |
| instead | adverb | work | 553 | The old system was hard to fix, so we built a new one instead. | The old system was hard to fix, so we built a new one ____. | en vez de eso | in the place of another thing, or in place of doing something else |
| affect | verb | work | 639 | How many customers does this bug affect? | How many customers does this bug ____? | afectar | to cause a change in someone or something, often a bad one |

### Lesson 93

**Theme:** *Everyday questions*, es *Preguntas de todos los días*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| state | noun | 199 | 331 | What state are you from? | What ____ are you from? | estado (parte de un país) | one of the parts that some countries are made of, each with its own government |
| teacher | noun | 496 | 368 | Who's your kid's teacher this year? | Who's your kid's ____ this year? | maestro o maestra | someone who helps students learn, as a job |
| figure | noun | 357 | 400 | Are you sure about this figure? The report says something different. | Are you sure about this ____? The report says something different. | cifra (menos común que «number») | a number that shows an amount, such as a cost in a report; less common than number when people talk |
| wonder | verb | 665 | 402 | I wonder why she left so early. Did something happen? | I ____ why she left so early. Did something happen? | preguntarse | to think about something that you do not know and would like to know |
| usually | adverb | 555 | 404 | I usually take the train, but today I'm driving. | I ____ take the train, but today I'm driving. | normalmente | most of the time, but not every time |

### Lesson 94

**Theme:** *What comes next*, es *Lo que sigue*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| figure out | phave | verb | Did you ever figure out what was causing the bug? | Did you ever ____ ____ what was causing the bug? | llegar a entender (después de pensarlo) | to come to understand something, or why it happens, after you think hard about it; more common than work out |
| pick out | phave | verb | Did your kid really pick out this book? It's great! | Did your kid really ____ ____ this book? It's great! | escoger (entre varios) | to choose one thing after you look at several of them |
| take down | phave | verb | Did somebody already take down the map by the door? | Did somebody already ____ ____ the map by the door? | descolgar | to move something from the wall or the high place where it was put, so that it is not there any more |
| move out | phave | verb | When did you move out of your old house? | When did you ____ ____ of your old house? | irse de la casa (para vivir en otra) | to leave the home you live in, with all your things, and go to live in another one |
| follow up | phave | verb | Did you ever follow up on that email from the customer? | Did you ever ____ ____ on that email from the customer? | dar seguimiento (a algo) | to do the next thing that is needed after something, such as a call or a meeting |

## Lessons 95 to 97

Round 10 of ADR 064 (#3331), drafted by Claude Opus 5.6: a work lesson, a band lesson and a unit lesson, appended at positions 95 to 97, around your code and your story, for the tasks of ADR 071, with `text-13`, the fifth text of the rounds, written for lesson 96. The owner signs the work words and the units by merging the pull request (ADR 064, section 5).

- **Work words.** Lesson 95 teaches five words for a daily, a bug, a request for help and an interview, each with `source: work`: the learner's work names them, and the owner's signature is their evidence. *grow* (NGSL 335), *main* (453) and *realize* (554) are headwords of band 1, and *block* (1020) of band 2; each still counts in its band. *main* waited since round 9, until *top*'s definition named it. *stuck* is off-list: the NGSL files it under *stick*, and the owner admitted it as a work word of its own on 2026-12-24 (ADR 064, section 1). It takes the place of *code* (1346), which the owner struck because they say it every day.
- **Band lesson.** Lesson 96 holds *concern*, the head of band 1's window in NGSL-Spoken 1.2 order (spoken 335), and four more of its 30: *program* (347), *parent* (348), *member* (370) and *less* (406). *concern* was passed over in round 8 because *problem* and *issue* fit its frames; as head the order now requires it, so it is taught as the noun, what you think may go wrong. *program* is the one on a computer. Passed over: *worry* waits a round, since it is *concern*'s own meaning; *road* waits, since *way* has *camino* and *road* is right in *Is this the way to the river?*; and those *Lessons 86 to 88*, *Lessons 89 to 91* and *Lessons 92 to 94* list.
- **Readiness.** *grow* is taught by lesson 95, *take* by lesson 18, *give* by lesson 25, *put* by lesson 31, *off* by lesson 28, *close* by lesson 16 and *down* by lesson 28. *up* and *in* are frame words admitted at lesson 1.
- **Order of the units.** Lesson 97 takes PHaVE's *grow up* (10), *take in* (134), *give in* (143), *put off* (146) and *close down* (148). The ranks and the senses were read on 2026-12-24 in the list its authors publish, outside the repository. Passed over, with the reason:
  - *come through* (138): *come out* fits its frames.
  - *give out* (142): *hand out* and *give away* fit its frames, and it shares its verb with *give in*.
  - *break off* (145): the next in line, not needed by the round.
  - *come about* (147): *turn out* fits its frames, and *happen* says it.
  - *put in* (149): it shares its verb with *put off*.
  - *set about* (150): it is written more than said.
  - *fill in* (141) and *go along* (144) are not ready: no lesson teaches *fill* or *along*.
  - The verbs lessons 77 to 94 pass over stay out for the reasons given there.
- **Senses.** Each unit is taught in its PHaVE sense of the highest share: *grow up*, go from child to adult (98 %); *take in*, give somebody a place to live (24.5 %), not understand fully (17.5 %); *give in*, stop resisting (100 %); *put off*, leave for a later time (68 %), not cause dislike (27.5 %); *close down*, stop operating (87 %).
- **Two shipped cards changed.** *highest* fits two frames of *top* (`word-53`), so its gloss is now *máximo (parecido a «highest»)*. *concern* fits both frames of *issue* (`word-271`), whose definition let it in, so that definition now ends *concern is more for something that you feel may go wrong*. The frames of both are unchanged.
- **Pairs with earlier words and units.** *main* against *top*, *first* and *only*: *the top thing I changed* is not said, and the gloss and the definition rule out the rest. *realize* against *know*, *see* and *learn*: the definition says *suddenly* and *on your own*. *grow* against *change*, *improve* and *earn*: the definition says *bigger*. *block* against *stop* and *affect*: the definition names *stop*, and *affect* does not keep anyone from going on. *stuck* against *blocked*, *stopped*, *late* and *still*: the frame says that the speaker does not know what else to try, and the definition sets apart waiting for someone. *concern* against *problem*, *issue* and *priority*: the definition says that it may go wrong. *program* against *system* and *site*: the definition says that you open it on a computer. *parent* against *teacher* and *manager*, *less* against *more* and *enough*, and *member* against *student* and *customer*: only the gloss and the definition. *grow up* against *end up* and *show up*: only the gloss and the definition. *take in* against *take on* and *bring in*: the definition names a place to live. *give in* against *give up*: *ceder* is not *renunciar a*, and the definition says *let someone else have what they want*. *put off* against *hold up* and *bring up*: the definition says *at a later time*. *close down* against *just close* and *break down*: *just* is in the frame, and the definition names a business.
- **Later frames.** Each of the 15 entries of lessons 92 to 94 gains one later frame, written for lesson 95.
- **Glosses.** *stuck* is glossed *atascado (sin saber cómo seguir)*. *grow* is glossed *crecer (hacerse más grande)*, and *grow up* *crecer (pasar de niño a adulto)*. *realize* is glossed *darse cuenta (de algo)*, never *realizar*. *take in* is glossed *acoger (en casa)*, *put off* *posponer*, and *close down* *cerrar (para siempre)*, since *close* has *cerrar*.

### Lesson 95

**Theme:** *Your code and your story*, es *Tu código y tu historia*. A work lesson.

| Lemma | Part of speech | Source | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| main | adjective | work | 453 | The main thing I changed is how the system sends emails. | The ____ thing I changed is how the system sends emails. | principal | more important than all the others, even when it is not the biggest |
| realize | verb | work | 554 | When did you realize something was wrong? | When did you ____ something was wrong? | darse cuenta (de algo) | to suddenly understand on your own something that was already true |
| grow | verb | work | 335 | How much did your team grow last year? | How much did your team ____ last year? | crecer (hacerse más grande) | to become bigger, as a company, a town or a child does |
| block | verb | work | 1020 | Will this bug block you, or can you work on another task? | Will this bug ____ you, or can you work on another task? | bloquear | to be the reason that someone cannot go on with a piece of work until something is fixed or done; stop can mean the same |
| stuck | adjective | work, off-list | — | I'm stuck on this bug. I don't know what else to try. | I'm ____ on this bug. I don't know what else to try. | atascado (sin saber cómo seguir) | not able to go on with something, because you do not know what to do next, and not because you have to wait for someone |

### Lesson 96

**Theme:** *People and programs*, es *Personas y programas*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| concern | noun | 303 | 335 | My main concern is the deadline. Everything else seems okay. | My main ____ is the deadline. Everything else seems okay. | preocupación (parecido a «worry») | something that you think about a lot, because you feel that it may go wrong; worry can mean the same |
| program | noun | 240 | 347 | What program did you use to make this map? | What ____ did you use to make this map? | programa | something that you open on a computer to do one kind of work, such as writing a report |
| parent | noun | 297 | 348 | You'll understand when you're a parent. | You'll understand when you're a ____. | padre o madre | a mother or a father |
| less | adjective | 253 | 406 | I want to spend less time on my phone. | I want to spend ____ time on my phone. | menos | a smaller amount of something; not as much |
| member | noun | 266 | 370 | Do I have to be a member to come in? | Do I have to be a ____ to come in? | miembro | one of the people who make up a group or a team |

### Lesson 97

**Theme:** *Big changes*, es *Grandes cambios*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| grow up | phave | verb | Did you grow up here, or did you move here for work? | Did you ____ ____ here, or did you move here for work? | crecer (pasar de niño a adulto) | to go from being a child to being a man or a woman |
| take in | phave | verb | We can't take in another person. Our house is full. | We can't ____ ____ another person. Our house is full. | acoger (en casa) | to give someone who needs it a place to live, in your own house |
| give in | phave | verb | Don't give in. You're right, and they know it. | Don't ____ ____. You're right, and they know it. | ceder | to stop fighting or saying no, and let someone else have what they want |
| put off | phave | verb | We can't put off this decision again. They need an answer today. | We can't ____ ____ this decision again. They need an answer today. | posponer | to decide to do something at a later time, not now |
| close down | phave | verb | They can't just close down the factory! Half the town works there. | They can't just ____ ____ the factory! Half the town works there. | cerrar (para siempre) | to end a business, such as a company or a market, so that it never opens again |

## Lessons 98 to 100

Round 11 of ADR 064 (#3334), drafted by Claude Opus 5.6: a work lesson, a band lesson and a unit lesson, appended at positions 98 to 100, around how the work is going, for the tasks of ADR 071. No text: `text-13` closed round 10, and a text closes every second round. The owner signs the work words and the units by merging the pull request (ADR 064, section 5).

- **Work words.** Lesson 98 teaches five words for a daily, a request for help, a bug, a change and an interview, each with `source: work`: the learner's work names them, and the owner's signature is their evidence. All five are headwords, so none is off-list: *rule* (NGSL 415), *trouble* (832) and *ahead* (974) of band 1, and *slow* (1118) and *proud* (1890) of band 2, taken ahead of their band. Each still counts in its band. *ahead*, *slow* and *rule* each make a unit of lesson 100 ready.
- **Band lesson.** Lesson 99 holds *lose*, the head of band 1's window in NGSL-Spoken 1.2 order (spoken 344), and four more of its 30: *along* (392), *form* (394), *worry* (407) and *front* (412). *lose* is taught as not knowing where a thing is, *form* as the paper to complete, and *front* in *in front of*. *worry* waited one round, since it is *concern*'s own meaning. *along* takes the place of *head* (378), because it makes *come along* ready. *road* still waits: it is right in *way*'s *Is this the way to the river?*
- **`grammar.json` gains one row**, *lose*, *lost*, *lost*, in `irregularVerbs`. The theme of lesson 65 holds *lost*, which reads as a form of *lose* once a lesson teaches the verb.
- **Readiness.** *ahead*, *slow* and *rule* are taught by lesson 98, *along* by lesson 99, *go* by lesson 2, *down* by lesson 28, *come* by lesson 4, *break* by lesson 70 and *off* by lesson 28. *out* is a frame word admitted at lesson 1.
- **Order of the units.** Lesson 100 takes PHaVE's *go ahead* (32), *slow down* (68), *come along* (112), *rule out* (123) and *break off* (145). The ranks and the senses were read on 2026-12-24 in the list its authors publish, outside the repository. Passed over, with the reason:
  - *catch up* (53): its first sense is only *be caught up*, a form no frame can hold.
  - *reach out* (59): its first sense is to stretch an arm, and the work one is second (ADR 064, *Not decided*).
  - *shut down* (66): it is right in the frame of *close down*, a signed row.
  - *hang up* (75): it is right in both frames of *put up*, a signed row.
  - *give out* (142): it is right in both frames of *put out*, a signed row, *Does your company put out a report every year?* and *They should put out an update about the new manager.*
  - *go along* (144): it shares its verb with *go ahead*.
  - The verbs lessons 77 to 97 pass over stay out for the reasons given there.
- **Senses.** Each unit is taught in its PHaVE sense of the highest share: *go ahead*, start without waiting (99 %); *slow down*, go at a slower pace (88.5 %); *come along*, appear or arrive (72.5 %), not go somewhere with somebody (20.5 %); *rule out*, decide that something is not the cause (93.5 %); *break off*, separate a part from a larger piece (40 %), not stop speaking (28 %).
- **Three shipped cards changed.** *worry* fits both frames of *concern* (`word-471`), so its gloss is now *preocupación (parecido a «worry»)* and its definition ends *worry can mean the same*. *trouble* fits *No problem, I can help you.*, so *problem* (`word-104`) is now *problema (más común que «trouble»)*, and its definition ends *more common than trouble*. *go ahead* fits *Come on, you can do it!*, so *come on* (`word-278`) is now *¡vamos! (para que alguien se esfuerce o se apure)*, as its definition already said. The shipped frames of the three are unchanged, and none is a signed row.
- **Pairs with earlier words and units.** *ahead* against *early*, *sure* and *part*: none goes before *of schedule* there. *trouble* against *problem* and *issue*: they need *a* after *having*, and the definition says so. *slow* against *bad* and *late*: the gloss and the definition. *rule* against *reason*, *process* and *problem*: the definition says what you must or must not do. *proud* against *sure*: the gloss and the definition. *lose* against *break*, *leave* and *sell*: *Look in the car* follows, and the definition says that you cannot find it. *along* against *by*, *to* and *around*: the definition goes from one end toward the other. *form* against *report*, *test* and *request*: the definition names your information and an office. *worry* against *think*, *care* and *ask*: the definition says that you feel bad. *front* against *back*: the definition names the side that you see first. *go ahead* against *go on*, *go in* and *go back*: *go on* has *pasar*, and the definition says *without waiting*. *slow down* against *hold on*, *sit down* and *turn around*, and *come along* against *come up* and *show up*: *show up every day* is to be present daily, *come up* is not said of a friend, and the gloss names *come around*. *rule out* against *take out*, *find out* and *point out*: the definition says that it is not the cause. *break off* against *break up*, *break down* and *take out*: the definition names a small part of something bigger, taken with the hands.
- **Later frames.** Each of the 15 entries of lessons 95 to 97 gains one later frame, written for lesson 98.
- **Glosses.** *ahead* is glossed *adelantado (con «of»)*, and *trouble* *dificultades (para hacer algo)*, since *problem* has *problema*. *front* is glossed *delante de (con «in» y «of»)*, the sense of the whole phrase. *go ahead* is glossed *hacerlo ya (sin esperar más)*, *come along* *llegar (a la vida de alguien; parecido a «come around»)*, since *show up* has *aparecer*, and *break off* *partir (un pedazo, con las manos)*.

### Lesson 98

**Theme:** *How the work is going*, es *Cómo va el trabajo*. A work lesson.

| Lemma | Part of speech | Source | NGSL 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| ahead | adverb | work | 974 | We're ahead of schedule, so we might deploy this week. | We're ____ of schedule, so we might deploy this week. | adelantado (con «of») | (followed by of) further on than you planned to be |
| trouble | noun | work | 832 | Do you have a minute? I'm having trouble with this bug. | Do you have a minute? I'm having ____ with this bug. | dificultades (para hacer algo) | used after have, with no a before it: when something is hard for you to do or to use |
| slow | adjective | work | 1118 | The site isn't down, but it's really slow today. | The site isn't down, but it's really ____ today. | lento | taking a lot of time to do something or to move; not fast |
| rule | noun | work | 415 | You can't merge your own change. That's a rule on our team. | You can't merge your own change. That's a ____ on our team. | regla | something that says what you must do or must not do, at work, at school or in a game |
| proud | adjective | work | 1890 | What project are you most proud of? | What project are you most ____ of? | orgulloso (con «of») | (followed by of) feeling very good about something that you did well, or about someone you love |

### Lesson 99

**Theme:** *The day of the interview*, es *El día de la entrevista*.

| Lemma | Part of speech | NGSL 1.2 rank | NGSL-Spoken 1.2 rank | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|---|
| lose | verb | 305 | 344 | Did you lose your phone again? Look in the car. | Did you ____ your phone again? Look in the car. | perder | to not know where something of yours is, so that you cannot find it |
| worry | verb | 653 | 407 | Don't worry about the interview. You'll be great. | Don't ____ about the interview. You'll be great. | preocuparse | to feel bad because you think that something may go wrong |
| form | noun | 257 | 394 | Can you help me with this form? I don't know what to write here. | Can you help me with this ____? I don't know what to write here. | formulario | a paper or a page with questions, where you write your name and other information for an office or a company |
| front | noun | 488 | 412 | There's a truck in front of my house. Is it yours? | There's a truck in ____ of my house. Is it yours? | delante de (con «in» y «of») | (used after in and before of) the place just outside a house, a car or another thing, on the side that you see first |
| along | adverb | 388 | 392 | Do you want to walk along the river after work? | Do you want to walk ____ the river after work? | a lo largo de | from one end of something long toward the other, such as a road |

### Lesson 100

**Theme:** *Take your time*, es *Tómate tu tiempo*. A unit lesson.

| Unit | Source | Part of speech | Frame | Gapped form | es gloss | Definition |
|---|---|---|---|---|---|---|
| go ahead | phave | verb | You can go ahead and deploy it. I don't have any more questions. | You can ____ ____ and deploy it. I don't have any more questions. | hacerlo ya (sin esperar más) | to start to do something without waiting any longer, often because someone says that it is okay |
| slow down | phave | verb | Can you slow down a little? There's a school here. | Can you ____ ____ a little? There's a school here. | ir más despacio | to move or do something less fast than before |
| rule out | phave | verb | We can rule out my change. The bug was already there last week. | We can ____ ____ my change. The bug was already there last week. | descartar (una causa) | to decide that something is not the cause of a problem, or that it is not possible |
| come along | phave | verb | She's great. Friends like that don't come along every day. | She's great. Friends like that don't ____ ____ every day. | llegar (a la vida de alguien; parecido a «come around») | to start to be part of your life, as a new person or a new job, often when you did not expect it |
| break off | phave | verb | Can you break off a little bit for me? I don't want the whole thing. | Can you ____ ____ a little bit for me? I don't want the whole thing. | partir (un pedazo, con las manos) | to use your hands to get a small part from something bigger, such as something you eat |

## Frames replaced on 2026-12-24

Twelve shipped frames of nine entries taught a false sense or failed a right answer, so each was replaced in its place (#3301; ADR 064, amendment of 2026-12-24). *station* changed its sense with them, from a place that makes power to a place for trains and buses.

| Lemma | From | New frame |
|---|---|---|
| full | lesson-18 | The city is full of people in the summer. |
| station | anchor | Many people work at the station. |
| station | lesson-18 | I'll wait for you in the station. |
| station | lesson-21 | What time does the station close? |
| try | lesson-25 | Can you try to find my report? |
| well | lesson-44 | The lesson went very well today. |
| down | lesson-29 | Can you take this down to the truck? |
| off | lesson-29 | Is the truck off? You can't clean it when it's on. |
| something | lesson-35 | I have something for you. |
| turn out | lesson-51 | Did the new house turn out to be too small? |
| turn out | lesson-53 | The course didn't turn out to be very good. |
| go in | anchor | Don't go in yet. They're doing an interview in there. |

## Texts

One text closes each run of four band lessons from lesson 31 through lesson 66 (ADR 049, #1273, #1276), and from lesson 68 one closes every second round, written for its band lesson (ADR 064). It holds every card word of the last four lessons that are no unit lesson, up to and including its `fromLessonId`: four band lessons through lesson 66, two work lessons and two band lessons from lesson 68, in any form the grammar admits, and no token unknown at its lesson. The gate checks both. Its length, 80 to 150 tokens in band 1 as `tokensOf` counts the title and the sentences, is checked by the review of check 7. Each text is told in the first person and names no one: through `text-8` by someone who lives in the town, and from `text-9` by someone at the workplace of `workplace.md`.

### text-1, lesson 31

**Title:** *A New Course*. **Band lessons:** 28 to 31. **Tokens:** 137. **In no card sense:** *before*.

> I live in a little old house down by the river. Some days the power is off, but the house is my own. This fall I started a course at the school. On the first day, I asked a man at the power station where the school was. He pointed to number 4 on the map, between the farm and the factory. I went through the field, and there it was. In the course, we talk about the news. The people in the course come from many places, such as the city. Both of the people I study with help me with the words I don't know. Today the mayor came to meet us. Before I leave, I put my new words on a list. I think this town is a great place to live.

### text-2, lesson 36

**Title:** *Free Time*. **Band lessons:** 33 to 36. **Tokens:** 132. **In no card sense:** *there*.

> My family came to this town from another country. Life here is very different from life in our old city. In my free time, I read a book by the river. For me, the river is the best part of the town. My children play in the big field by the school, and they always come home late. One day a week, a woman at the station asks me questions about my country. She has a great interest in the world. She asks why we came here and what we did in our old country. I also like to hear about her family. She wants to become a worker at the new factory. There is always something new to do here, and I have never had so much free time.

### text-3, lesson 41

**Title:** *A Small Business*. **Band lessons:** 38 to 41. **Tokens:** 127.

> This month, my friend and I moved to the town to start a business. We live in a little house on a high hill, with farms all around it. Every day we leave home early and go down to our office by the station. We bring food from the farms to the people of the town. The office is open all day, and each worker has a job. A small group of workers helps us. Few people in town have a truck, so they need us. While we work, we talk about the news. My friend says we must keep some money for the winter. Let me tell you what I think: our business might be small, but it is important to the town.

### text-4, lesson 46

**Title:** *At the Market*. **Band lessons:** 43 to 46. **Tokens:** 147. **In no card sense:** *get*.

> This spring, the town began a new market by the river. The government set a goal for it: good food from the farms for every home. I love the market, and I go there every week. You can buy many kinds of food there. To get there, follow the river down the hill and turn at the old factory. The children run to the river while we buy food. I always have a list in my hand. The market seems small, but the fact is, it has a lot of food. The office by the market has information about each farm. The pay for each worker includes some food. The mayor is away this week, but the workers know the plan. What will happen in the winter? Some people believe the market will close. In that case, we will buy food at the farms.

### text-5, lesson 51

**Title:** *Study Night*. **Band lessons:** 48 to 51. **Tokens:** 137. **In no card sense:** *one*, *just*, *got*, *end*, *last*.

> My kids have a big test at school tomorrow, so we studied at home last night. They have to remember a lot of words, about half the book. One of them knows most of the words, but the other one isn't quite ready. After an hour, the other one asked if it was okay to stop for a bit. I said yes, and I asked if she needed anything else. She wasn't sure, so we just talked. After that, we got all our stuff and started again. It was sort of late when we stopped, but the kids said thank you. At the end of the night, I asked if they were ready, and they both said yeah. It was actually a nice night. They'll probably do well tomorrow. Maybe they'll even like the test.

### text-6, lesson 56

**Title:** *A Bad Morning*. **Band lessons:** 53 to 56. **Tokens:** 130. **In no card sense:** *there*, *asked*, *help*.

> This morning, there was a problem with my car. I don't understand cars, so I asked somebody for help. A student from the school came, and we looked at the car together. She was pretty sure it was a small issue. I had to sit and wait for a minute. Then she had an idea, but it was hard to do. I was late to the office, so I said sorry. I didn't have enough money for a new car, though. On the way home, I went to the market, where you can buy food by the pound. The student came back at night, and the car is okay now. Anyway, I guess everything is good now. It was a bad morning, but not a bad day.

### text-7, lesson 61

**Title:** *A New Home*. **Band lessons:** 58 to 61. **Tokens:** 147.

> A couple of weeks ago, I came to this town to work on a farm. I didn't have a room, and I had nothing to do at night. A guy from the farm said I could stay with his family. His house isn't far from the farm, so I walk there every morning. I wasn't sure whether I had enough money for a room, but he had an idea. Now we have a deal. I help his family, and I can eat whatever I want. Every night, we eat together and watch the news. Their kid's team is in the next round, so the whole family will go and watch. The kid always says please and thank you. I don't mind working on the farm. I already love it here. It's the best home I have ever had, and it's exactly what I needed.

### text-8, lesson 66

**Title:** *A Day in the City*. **Band lessons:** 63 to 66. **Tokens:** 146.

> Once a week, I go to the city, on the other side of the river, for a course. In today's lesson, there was a term I didn't understand, so I asked about it. The answer was clear when I saw an example. After that, everybody was able to use it. Then I went to the market. There were a lot of people in line, so I waited until I was next. It was hard to pick what to buy, but I didn't spend much money. They didn't have an item I needed, and the next market didn't either. A person from the course wanted to speak with me on the phone. We only talked for a second, but she said I could start a new course. Sometimes the city is hard for me, but I suppose it was a good day.

### text-9, lesson 72

**Title:** *A Bug Before the Deadline*. **Lessons:** 68, 69, 71 and 72, two work lessons and two band lessons. **Tokens:** 150. **In no card sense:** *before*, *site*, *first*, *too*, *took*, *change*, *made*, *like*, *time*.

> I work on a small team, and this week our schedule is full. The deadline for the new site is tomorrow. This morning, I got an email about a bug. At first, I didn't think it was real, but then I saw it too. Something was wrong with the system, and I couldn't buy anything on the site. It took me an hour to find the reason. It was my own change. Everybody agreed it made no sense to deploy the site like that. Obviously, I had to fix it today. A woman on my team had some feedback for me, and then she approved my new change. I merged it, and this time it didn't break anything. Before I went home, I had to give everybody an update. We haven't deployed the site yet, but we're ready. I hope tomorrow is a good day.

### text-10, lesson 78

**Title:** *Stay or Go?* **Lessons:** 74, 75, 77 and 78, two work lessons and two band lessons. **Tokens:** 149. **In no card sense:** *last*, *took*, *one*, *take*, *work*.

> I like my team, but we haven't had a new project since last year, and I like a challenge. A month ago, I applied for a job at another company. I didn't think I had enough experience, but the interview was easy. The process took a few weeks. This morning, I was standing in the office, holding my phone, when I saw the email. It was an offer! The salary is good, but I care more about the role, and it's bigger than the one I have now. I talked to my manager, and she was nice about it. She said it's my decision, and I should take at least a day to think about it. Would I rather stay or go? I don't want to cause problems for my team, and work won't be the same without them. I have to give the new company an answer tomorrow.

### text-11, lesson 84

**Title:** *A Late Start*. **Lessons:** 80, 81, 83 and 84, two work lessons and two band lessons. **Tokens:** 148. **In no card sense:** *there*, *late*, *pick*, *opened*, *got*, *take*, *meeting*, *work*.

> Today we had to discuss a request from another company. It's our top priority, so I wanted to be at the office early. But there was a delay at the station, and my train was an hour late. A woman on my team had to drive over and pick me up. When I opened the office door, everybody was already talking. I got some water and said I was sorry. My manager said it didn't matter. She wanted my opinion. I had to explain each task in the plan and give the team an estimate. The work would certainly take more than a month, and that was too long. Then somebody suggested a solution. Perhaps we could build a small part first and show it to the company next week. That sounded good, but we didn't decide today. After the meeting, we ordered some food.

### text-12, lesson 90

**Title:** *A Good Story*. **Lessons:** 86, 87, 89 and 90, two work lessons and two band lessons. **Tokens:** 150. **In no card sense:** *site*, *anything*, *called*, *asked*, *working*, *like*, *took*, *time*, *going*, *first*.

> Yesterday was hard, but it's a good story now. We sell books on our site, and people love our service. In the morning, someone wrote to us. She was a young customer, and she couldn't buy anything. I called her and asked her to share her screen. When she started to type her name, the site stopped working. I didn't have access to the system, so I had to check with my manager. Then I got a link from my manager, and I was in. I wrote each step on paper. In the past, a bug like that took days. This time, the result was better: we fixed it in an hour. My phone was under all that paper, with a new email: the customer said thank you. Today we're going to improve the process. But first, I want to look at the view from our office.

### text-13, lesson 96

**Title:** *A New Team Member*. **Lessons:** 92, 93, 95 and 96, two work lessons and two band lessons. **Tokens:** 149. **In no card sense:** *going*, *like*, *change*, *tested*, *test*, *took*.

> Our team is going to grow this year. A new team member started a week ago. She was a teacher in another state, and now she works with us. She's a parent, like me, so we usually talk about our kids. Yesterday we talked about her first change instead. She wanted to add a step to our main program. My concern was that it could affect almost every customer. I didn't want to block her, so we tested it together. The test took less time than we expected, but one figure in the test report was wrong. We were stuck for an hour, and I wondered if we should stop. Then she realized the bug wasn't in her change. It was my own bug, from a month ago! I fixed it, and she merged her change this morning. I think she's going to do well.
