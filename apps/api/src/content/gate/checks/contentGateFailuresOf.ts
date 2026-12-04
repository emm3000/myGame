import type { GateContent } from '../GateContent'
import { checkChrome } from './checkChrome'
import { checkFrames } from './checkFrames'
import { checkGlosses } from './checkGlosses'
import { checkGrammar } from './checkGrammar'
import { checkLexicon } from './checkLexicon'
import { checkOrder } from './checkOrder'
import { checkSkill } from './checkSkill'
import { checkTexts } from './checkTexts'
import { checkTextWords } from './checkTextWords'
import { checkWordNeed } from './checkWordNeed'

const checks: ReadonlyArray<(content: GateContent) => ReadonlyArray<string>> = [
  checkLexicon,
  checkOrder,
  checkFrames,
  checkGlosses,
  checkSkill,
  checkGrammar,
  checkTexts,
  checkTextWords,
  checkWordNeed,
  checkChrome,
]

export const contentGateFailuresOf = (content: GateContent): ReadonlyArray<string> =>
  checks.flatMap((check) => check(content))
