import type { ReactElement } from 'react'
import { NewsEntry } from './NewsEntry'
import type { NewsRow } from './newsRowOf'

export function NewsList({ rows }: { readonly rows: ReadonlyArray<NewsRow> }): ReactElement {
  return (
    <ol className="m-0 flex list-none flex-col p-0">
      {rows.map((row) => (
        <NewsEntry key={row.key} row={row} />
      ))}
    </ol>
  )
}
