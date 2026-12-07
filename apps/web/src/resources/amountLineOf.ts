import type { ResourceAmounts, ResourceKind } from '@mygame/contracts'
import type { ChromeCatalog } from '../copy/PlayerCopy'
import { formatQuantity } from '../design-system/formatQuantity'
import { townResourceNameOf } from './townResourceNameOf'

export function amountLineOf(
  catalog: ChromeCatalog,
  resource: ResourceKind,
  amounts: ResourceAmounts,
): string {
  return catalog.townAmount({
    amount: formatQuantity(amounts[resource]),
    resource: townResourceNameOf(catalog, resource),
  })
}
