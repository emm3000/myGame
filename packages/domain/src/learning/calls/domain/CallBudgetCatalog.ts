import type { CallBudget } from './CallBudget'

export interface CallBudgetCatalog {
  callBudget(): CallBudget
}
