import type { PlayerCopy } from '../copy/PlayerCopy'
import type { Label } from '../design-system/Label'
import { skillRatesLineOf } from '../review/skillRatesLineOf'
import { placeNameOf } from './placeNameOf'
import type { Registered } from './registeredBetween'

export function registeredLabelsOf(
  copy: PlayerCopy,
  { places, retainedWords, rates }: Registered,
): ReadonlyArray<Label> {
  const placeLabels = places.map(({ place, level }) =>
    copy.chrome((catalog) =>
      catalog.reportNewsBuildingWorkFinished({ place: placeNameOf(catalog, place), level }),
    ),
  )
  const ringLabels =
    retainedWords === undefined
      ? []
      : [
          copy.chrome((catalog) =>
            catalog.shellRetainedWords({ count: retainedWords.count, total: retainedWords.total }),
          ),
        ]
  const rateLabels = rates.map(({ resource, ratePerHourBefore, ratePerHourAfter }) =>
    skillRatesLineOf(copy, resource, ratePerHourBefore, ratePerHourAfter),
  )
  return [...placeLabels, ...ringLabels, ...rateLabels]
}
