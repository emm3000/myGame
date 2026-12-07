import type { ButtonState } from './ButtonState'
import { blockFocusTargetClass, focusTargetClass } from './focusTargetClass'

export type ActionTone = 'go' | 'outlined' | 'goOutlined'

export type PlainTone = 'readingWord' | 'sunkenReadingWord' | 'blockWord'

export type ButtonTone = ActionTone | 'link' | 'row' | PlainTone

const centeredClass = 'inline-flex items-center justify-center'

const actionFrameClass = `${centeredClass} gap-2 rounded-md py-2 text-center font-sans ${focusTargetClass}`

const outlinedFrameClass = `${actionFrameClass} min-h-secondary px-5 text-label`

const wordFrameClass = `${centeredClass} min-h-control min-w-12 rounded-sm border-0 bg-transparent p-0 align-baseline font-sans underline`

const readingWordFrameClass = `${wordFrameClass} text-reading underline-offset-2`

const frameClass: Readonly<Record<ButtonTone, string>> = {
  go: `${actionFrameClass} min-h-action px-6 text-button`,
  outlined: outlinedFrameClass,
  goOutlined: outlinedFrameClass,
  link: `${centeredClass} min-h-control min-w-12 gap-2 rounded-sm border-0 bg-transparent px-1 py-2 font-sans text-label text-ink ${focusTargetClass}`,
  readingWord: `${readingWordFrameClass} text-on-block ${blockFocusTargetClass}`,
  sunkenReadingWord: `${readingWordFrameClass} text-ink ${focusTargetClass}`,
  blockWord: `${wordFrameClass} text-left text-word text-on-block underline-offset-4 ${blockFocusTargetClass}`,
  row: `flex min-h-secondary w-full items-center gap-3 rounded-sm border-0 bg-transparent px-0 pt-3 text-left ${focusTargetClass}`,
}

const canClass: Readonly<Record<ButtonTone, string>> = {
  go: 'border border-go bg-go text-on-go',
  outlined: 'border-control border-ink bg-transparent text-ink',
  goOutlined: 'border-control border-go bg-transparent text-ink',
  link: 'underline underline-offset-2',
  readingWord: '',
  sunkenReadingWord: '',
  blockWord: '',
  row: '',
}

const heldClass = 'border border-line-strong bg-surface-sunken text-ink-muted'

const cursorClass: Readonly<Record<ButtonState['kind'], string>> = {
  can: 'cursor-pointer',
  working: 'cursor-progress',
  blocked: 'cursor-not-allowed',
  marked: 'cursor-pointer',
}

const stateClassOf = (tone: ButtonTone, state: ButtonState['kind']): string => {
  if (state === 'can') {
    return canClass[tone]
  }
  if (tone === 'link') {
    return ''
  }
  return state === 'working' ? heldClass : `${heldClass} border-dashed`
}

export const buttonClassOf = (tone: ButtonTone, state: ButtonState['kind']): string =>
  `${frameClass[tone]} ${cursorClass[state]} ${stateClassOf(tone, state)}`
