# Licence of the sentence feedback datasets

Everything in `apps/ai/datasets/sentence-feedback/` is shared under the Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International licence (CC BY-NC-SA 4.0), https://creativecommons.org/licenses/by-nc-sa/4.0/. Its condition holds while Townword charges nothing (ADR 062).

## The source

Each sentence and its four references are copied from the dev split or the test split of JFLEG, the JHU FLuency-Extended GUG corpus, by Courtney Napoles, Keisuke Sakaguchi and Joel Tetreault: *JFLEG: A Fluency Corpus and Benchmark for Grammatical Error Correction*, EACL 2017, https://aclanthology.org/E17-2037/. The corpus is https://github.com/keisks/jfleg, files `dev/dev.src`, `dev/dev.ref0` to `dev/dev.ref3`, `test/test.src` and `test/test.ref0` to `test/test.ref3`, licensed CC BY-NC-SA 4.0.

JFLEG extends the GUG corpus, and its README also cites that corpus's paper: Michael Heilman, Aoife Cahill, Nitin Madnani, Melissa Lopez, Matthew Mulholland and Joel Tetreault, *Predicting Grammaticality on an Ordinal Scale*, ACL 2014, https://aclanthology.org/P14-2029/.

## What Townword changed

JFLEG's tokens are joined into plain text by the rule of `apps/ai/datasets/README.md`, and 198 of its 754 dev sentences and 34 of its 747 test sentences are kept, each with an id naming its line and a label, by the selection that README states. Nothing else is changed. These changes are shared under the same licence: anyone may reuse them with attribution to JFLEG's authors and to Townword, for no commercial purpose.
