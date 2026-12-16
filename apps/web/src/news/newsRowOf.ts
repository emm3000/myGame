import type { ResourceAmounts, TownNewsItem } from '@mygame/contracts'
import type { ChromeCatalog, PlayerCopy } from '../copy/PlayerCopy'
import type { Label } from '../design-system/Label'
import { amountsLineOf } from '../resources/amountsLineOf'
import { townResourceNameOf } from '../resources/townResourceNameOf'
import { formatInstant } from '../time/formatInstant'
import { placeNameOf } from '../town/placeNameOf'
import { newsKeyOf } from './newsKeyOf'

export interface NewsRow {
  readonly key: string
  readonly occurredAt: string
  readonly instant: Label
  readonly line: Label
  readonly amounts: Label | undefined
}

type NewsOf<Kind extends TownNewsItem['kind']> = Extract<TownNewsItem, { readonly kind: Kind }>

const buildingWorkLineOf = (
  catalog: ChromeCatalog,
  { kind, params }: NewsOf<'buildingWorkFinished' | 'buildingWorkStopped'>,
): string => {
  const subject = { place: placeNameOf(catalog, params.building), level: params.level }
  return kind === 'buildingWorkFinished'
    ? catalog.reportNewsBuildingWorkFinished(subject)
    : catalog.reportNewsBuildingWorkStopped(subject)
}

const skillLineOf = (catalog: ChromeCatalog, { params }: NewsOf<'skillEarned'>): string =>
  catalog.reportNewsSkillEarned({
    resource: townResourceNameOf(catalog, params.resource),
    percent: params.ratePercent,
  })

function lineOf(catalog: ChromeCatalog, item: TownNewsItem): string {
  switch (item.kind) {
    case 'buildingWorkFinished':
    case 'buildingWorkStopped':
      return buildingWorkLineOf(catalog, item)
    case 'lessonStudied':
      return catalog.reportNewsLessonStudied()
    case 'lessonStopped':
      return catalog.reportNewsLessonStopped()
    case 'skillEarned':
      return skillLineOf(catalog, item)
    case 'becameCity':
      return catalog.reportNewsBecameCity()
    default: {
      const unreachable: never = item
      return unreachable
    }
  }
}

const amountsPhraseOf = (
  catalog: ChromeCatalog,
  phrase: (params: { amounts: string }) => string,
  amounts: ResourceAmounts,
): string | undefined => {
  const line = amountsLineOf(catalog, amounts)
  return line === undefined ? undefined : phrase({ amounts: line })
}

function amountsOf(catalog: ChromeCatalog, item: TownNewsItem): string | undefined {
  switch (item.kind) {
    case 'buildingWorkStopped':
      return amountsPhraseOf(catalog, catalog.reportNewsRefund, item.params.refund)
    case 'buildingWorkFinished':
    case 'lessonStudied':
    case 'lessonStopped':
    case 'skillEarned':
    case 'becameCity':
      return undefined
    default: {
      const unreachable: never = item
      return unreachable
    }
  }
}

const amountsLabelOf = (copy: PlayerCopy, item: TownNewsItem): Label | undefined => {
  const label = copy.chrome((catalog) => amountsOf(catalog, item) ?? '')
  return label.text === '' ? undefined : label
}

export function newsRowOf(copy: PlayerCopy, item: TownNewsItem, now: Date): NewsRow {
  return {
    key: newsKeyOf(item),
    occurredAt: item.occurredAt,
    instant: copy.chrome((catalog) => formatInstant(catalog, new Date(item.occurredAt), now)),
    line: copy.chrome((catalog) => lineOf(catalog, item)),
    amounts: amountsLabelOf(copy, item),
  }
}
