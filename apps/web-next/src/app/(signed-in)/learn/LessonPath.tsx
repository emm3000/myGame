import type { ReactElement } from 'react'
import type { ChromeCatalog } from '@/copy/PlayerCopy'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LabelText } from '@/design-system/LabelText'
import type { Lesson } from '@/learner/Lesson'

type Standing = Lesson['words'][number]['standing']

interface Step {
  readonly nameOf: (catalog: ChromeCatalog) => string
  readonly reachedAt: ReadonlyArray<Standing>
}

const steps: ReadonlyArray<Step> = [
  {
    nameOf: (catalog) => catalog.lessonsPathStudied(),
    reachedAt: ['recognize', 'recall', 'hold', 'retained'],
  },
  {
    nameOf: (catalog) => catalog.lessonsPathRead(),
    reachedAt: ['recall', 'hold', 'retained'],
  },
  {
    nameOf: (catalog) => catalog.lessonsPathReviewed(),
    reachedAt: ['hold', 'retained'],
  },
  {
    nameOf: (catalog) => catalog.lessonsPathLearned(),
    reachedAt: ['retained'],
  },
]

export function LessonPath({ words }: { readonly words: Lesson['words'] }): ReactElement | null {
  const { chrome } = usePlayerCopy()
  const started = words.filter(({ standing }) => standing !== 'notStarted')
  if (started.length === 0) {
    return null
  }
  return (
    <dl className="m-0 grid grid-cols-2 gap-x-4 gap-y-2 md:grid-cols-4">
      {steps.map(({ nameOf, reachedAt }) => {
        const count = started.filter(({ standing }) => reachedAt.includes(standing)).length
        return (
          <div key={reachedAt[0]} className="flex flex-col">
            <dt className="font-sans text-caption text-ink-muted">
              <LabelText label={chrome(nameOf)} />
            </dt>
            <dd className="m-0 font-sans text-body text-ink tabular-nums">
              <LabelText
                label={chrome((catalog) =>
                  catalog.lessonsPathCount({ count, total: started.length }),
                )}
              />
            </dd>
          </div>
        )
      })}
    </dl>
  )
}
