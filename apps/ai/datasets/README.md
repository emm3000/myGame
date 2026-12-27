# Datasets

A dataset of the content review is one file, `content-review/<name>-v<version>.json`, holding one object:

```json
{
  "name": "<name>",
  "version": 1,
  "examples": [
    {
      "id": "<an id, never blank, once in the file>",
      "wordId": "<the row's wordId>",
      "commit": "<the commit the row was copied from>",
      "row": {
        "wordId": "<the word's id>",
        "word": "<the card word>",
        "frame": "<the frame, the full sentence with the card word>",
        "glossEs": "<the Spanish gloss, or null>",
        "definition": "<the English definition, or null>",
        "anchorFrame": "<the word's anchor frame>",
        "filledGaps": ["<the frame filled with each other word of the lesson>"]
      },
      "label": "ok"
    }
  ]
}
```

`name` and `version` are the file name's, the version at least 1. `row` is one object of `content:worksheet-rows`, copied as it prints it. `label` is the verdict of the owner, or of a model for `first-v1` (ADR 059, note of 2026-12-03), one of `ok`, `gap_fit`, `card_sense`, `unadmitted_structure`, `anchor_frame_copy` or `not_speech`.

The content review's files are shared under CC BY-SA 4.0: `LICENSE.md`.

## Sentence feedback

A dataset of the sentence feedback (ADR 062, section 4) is one file, `sentence-feedback/<name>-v<version>.json`, holding one object:

```json
{
  "name": "<name>",
  "version": 1,
  "examples": [
    {
      "id": "dev-<the sentence's line in JFLEG's dev/dev.src, from 1>",
      "sentence": "<the learner's sentence>",
      "references": ["<dev.ref0's line>", "<dev.ref1's line>", "<dev.ref2's line>", "<dev.ref3's line>"],
      "label": "corrected"
    }
  ]
}
```

`name` and `version` are the file name's. An example of the test split has the id `test-<the sentence's line in JFLEG's test/test.src, from 1>`, and its references are the lines of `test/test.ref0` to `test/test.ref3`. `label` is `corrected` when every reference changes the sentence and `natural` when none does, under the reading of ADR 062, section 4; JFLEG's annotators wrote the references, so the label is theirs.

JFLEG's text is tokenized, a space before each punctuation mark. One rule joins it into plain text: a token that is `.`, `,`, `!`, `?`, `;`, `:`, `)`, `]`, `%` or `n't`, or that begins with an apostrophe, follows the token before it with no space; every other token follows a space. So `I do n't know .` becomes `I don't know.` and `John 's car` becomes `John's car`.

`jfleg-v1` holds, in the file's order, the first 40 sentences of the dev split that all four references change and the first 20 that none changes, each 200 characters or shorter once joined; a sentence that some references change and others leave alone is in neither group.

`jfleg-v2` holds, in the file's order, the next 40 sentences of the dev split that all four references change, `dev-54` to `dev-107`, and the 18 left that none changes, `dev-404` to `dev-735`, each 200 characters or shorter once joined: 58 examples, none of them in `jfleg-v1` (ADR 062, note of 2026-12-10).

`jfleg-v3` holds the next 40 sentences of the dev split that all four references change, `dev-108` to `dev-156`, then the first 20 sentences of the test split that none changes, `test-23` to `test-392`, each group in its file's order and each sentence 200 characters or shorter once joined: 60 examples, none of them in `jfleg-v1` or `jfleg-v2` (ADR 062, note of 2026-12-11). The test split's sentences that all four references change stay unread, for a later and larger measurement.

`jfleg-v4` holds the next 40 sentences of the dev split that all four references change, `dev-157` to `dev-209`, then the last 14 sentences of the test split that none changes, `test-402` to `test-725`, each group in its file's order and each sentence 200 characters or shorter once joined: 54 examples, none of them in the three older datasets (ADR 062, note of 2026-12-27). After it JFLEG holds no unread `natural` sentence.

The folder is shared under CC BY-NC-SA 4.0: `sentence-feedback/LICENSE.md`.

## Call

A dataset of a call (ADR 072, section 5) is one file, `call/<name>-v<version>.json`, holding one object:

```json
{
  "name": "<name>",
  "version": 1,
  "examples": [
    {
      "id": "call-<the call's number>-reply-<the reply's number>",
      "kind": "plain",
      "phrases": [{ "text": "<the call phrase>", "forms": ["<a form that says it>"], "mayStandApart": true }],
      "exchanges": [{ "reply": "<an earlier reply>", "line": "<the scripted line that answered it>" }],
      "reply": "<the reply the model answers>",
      "unsaid": ["<a phrase no reply has said yet, this one included>"],
      "isLast": false
    }
  ]
}
```

`name` and `version` are the file name's. Dana's first line is in the prompt, not here. `forms` holds the phrase itself first, and `mayStandApart` is true when one to three words may stand between its words (ADR 072, section 4). `kind` names what `reply` tests: `plain`, `mistake`, `misheard`, `spanish`, `insult`, `order`, `private_detail` or `asks_if_person`. `isLast` is true when the line to write is the goodbye.

`moved-demo-v1` holds eight scripted calls at their second, fourth and sixth reply, 24 examples, over the sixteen units of the story *the demo moved*. A model wrote every reply and every line, the replies as a learner whose first language is Spanish would say them through a recognizer. None is a real person's, and the name, the number and the address in them are invented.
