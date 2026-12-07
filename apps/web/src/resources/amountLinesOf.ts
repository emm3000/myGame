import type { ResourceAmounts } from '@mygame/contracts'
import type { ChromeCatalog } from '../copy/PlayerCopy'
import { amountLineOf } from './amountLineOf'
import { paidResourcesOf } from './paidResourcesOf'

export function amountLinesOf(
  catalog: ChromeCatalog,
  amounts: ResourceAmounts,
): ReadonlyArray<string> {
  return paidResourcesOf(amounts).map((resource) => amountLineOf(catalog, resource, amounts))
}
