import type { Label } from '../design-system/Label'

export type NextStepAction =
  | { readonly label: Label; readonly to: '/reviews' }
  | { readonly label: Label; readonly to: '/learn/lessons/$lessonId'; readonly lessonId: string }
