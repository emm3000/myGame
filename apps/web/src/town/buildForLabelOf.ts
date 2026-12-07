import type { ResourceAmounts } from '@mygame/contracts'
import type { PlayerCopy } from '../copy/PlayerCopy'
import { conjunctionOf } from '../design-system/conjunctionOf'
import type { Label } from '../design-system/Label'
import { amountLinesOf } from '../resources/amountLinesOf'

export const buildForLabelOf = (copy: PlayerCopy, cost: ResourceAmounts): Label =>
  copy.chrome((catalog) =>
    catalog.todayBuildFor({ cost: conjunctionOf(catalog, amountLinesOf(catalog, cost)) }),
  )
