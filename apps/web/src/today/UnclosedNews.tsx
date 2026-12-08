import type { Report, TownNewsItem } from '@mygame/contracts'
import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import { ButtonLink } from '../design-system/ButtonLink'
import { FormAlert } from '../design-system/FormAlert'
import { LabelText } from '../design-system/LabelText'
import { ReadFailed } from '../design-system/ReadFailed'
import { workingStateOf } from '../design-system/workingStateOf'
import { NewsEntry } from '../news/NewsEntry'
import { NewsLines } from '../news/NewsLines'
import { type NewsRow, newsRowOf } from '../news/newsRowOf'
import { refusalLineOf } from '../refusals/refusalLineOf'
import { Achievement } from './Achievement'
import { isAchievement } from './isAchievement'
import { TodaySection } from './TodaySection'
import type { UnclosedNewsHandle } from './useUnclosedNews'

const eventsDrawn = 3

export interface UnclosedNewsProps {
  readonly news: UnclosedNewsHandle
  readonly now: Date
  readonly onClosed: () => void
}

function AchievementEntry({ row }: { readonly row: NewsRow }): ReactElement {
  const lineId = useId()
  return (
    <li>
      <Achievement labelledBy={lineId}>
        <NewsLines row={row} ground="block" lineId={lineId} />
      </Achievement>
    </li>
  )
}

function Events({
  items,
  now,
}: {
  readonly items: ReadonlyArray<TownNewsItem>
  readonly now: Date
}): ReactElement {
  const copy = usePlayerCopy()
  return (
    <ol className="m-0 flex list-none flex-col gap-2 p-0">
      {items.slice(0, eventsDrawn).map((item) => {
        const row = newsRowOf(copy, item, now)
        return isAchievement(item) ? (
          <AchievementEntry key={row.key} row={row} />
        ) : (
          <NewsEntry key={row.key} row={row} />
        )
      })}
    </ol>
  )
}

function CloseNews({
  news,
  readAt,
  onClosed,
}: Omit<UnclosedNewsProps, 'now'> & { readonly readAt: Report['readAt'] }): ReactElement {
  const { chrome, fixedCopy } = usePlayerCopy()
  const { closeRefusal } = news
  return (
    <>
      {closeRefusal !== undefined && (
        <FormAlert message={fixedCopy((catalog) => refusalLineOf(catalog, closeRefusal))} />
      )}
      <Button
        type="button"
        tone="outlined"
        state={workingStateOf(
          news.isClosing,
          chrome((catalog) => catalog.shellSending()),
        )}
        onClick={() => news.close(readAt, onClosed)}
      >
        <LabelText label={chrome((catalog) => catalog.reportNewsClose())} />
      </Button>
    </>
  )
}

const bodyOf = (
  { news, now, onClosed }: UnclosedNewsProps,
  { chrome, fixedCopy }: ReturnType<typeof usePlayerCopy>,
): ReactElement | null => {
  const { state, reread } = news
  switch (state.kind) {
    case 'loading':
      return null
    case 'refused':
      return (
        <ReadFailed
          message={fixedCopy((catalog) => refusalLineOf(catalog, state.refusal))}
          retryLabel={chrome((catalog) => catalog.townTryAgain())}
          retryTone="outlined"
          onRetry={reread}
        />
      )
    case 'read':
      return state.items.length === 0 ? null : (
        <>
          <Events items={state.items} now={now} />
          <CloseNews news={news} readAt={state.readAt} onClosed={onClosed} />
          <ButtonLink tone="door" to="/town/news">
            <LabelText label={chrome((catalog) => catalog.reportNewsAll())} />
          </ButtonLink>
        </>
      )
  }
}

export function UnclosedNews(props: UnclosedNewsProps): ReactElement | null {
  const copy = usePlayerCopy()
  const body = bodyOf(props, copy)
  return (
    body && (
      <TodaySection title={copy.chrome((catalog) => catalog.reportNewsTitle())}>
        {body}
      </TodaySection>
    )
  )
}
