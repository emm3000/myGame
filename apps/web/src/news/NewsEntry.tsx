import type { ReactElement } from 'react'
import { NewsLines } from './NewsLines'
import type { NewsRow } from './newsRowOf'

export function NewsEntry({ row }: { readonly row: NewsRow }): ReactElement {
  return (
    <li className="flex flex-col gap-1 border-line border-t py-3">
      <NewsLines row={row} ground="paper" />
    </li>
  )
}
