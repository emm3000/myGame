import { chromeWithFiguresOf } from '../copy/chromeWithFiguresOf'
import type { ChromeCatalog, PlayerCopy } from '../copy/PlayerCopy'
import type { Label } from '../design-system/Label'

const levelLineOf = (
  catalog: ChromeCatalog,
  figure: (text: string) => string,
  level: number,
): string =>
  level === 0 ? catalog.townNotBuilt() : catalog.townLevel({ level: figure(String(level)) })

export const placeLevelLabelOf = (copy: PlayerCopy, level: number): Label =>
  chromeWithFiguresOf(copy, (catalog, figure) => levelLineOf(catalog, figure, level))

export const placeInWorkLabelOf = (copy: PlayerCopy, level: number): Label =>
  chromeWithFiguresOf(copy, (catalog, figure) =>
    level === 0
      ? catalog.townInWork()
      : `${levelLineOf(catalog, figure, level)} · ${catalog.townInWork()}`,
  )
