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

`name` and `version` are the file name's, the version at least 1. `row` is one object of `content:worksheet-rows`, copied as it prints it. `label` is the owner's, one of `ok`, `gap_fit`, `card_sense`, `unadmitted_structure`, `anchor_frame_copy` or `not_speech`.

The files are shared under CC BY-SA 4.0: `LICENSE.md`.
