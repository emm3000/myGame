import type { ReactElement, ReactNode } from 'react'

export function TodayList({ children }: { readonly children: ReactNode }): ReactElement {
  return <ul className="m-0 flex list-none flex-col p-0">{children}</ul>
}
