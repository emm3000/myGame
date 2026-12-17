import { createFileRoute } from '@tanstack/react-router'
import type { ReactElement } from 'react'
import type { TextRead } from '../../api/apiClient'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import { LoadingSkeleton, type LoadingSkeletonProps } from '../../design-system/LoadingSkeleton'
import { LessonsColumnTitled } from '../../lessons/LessonsColumnTitled'
import { LessonsReadFailed } from '../../lessons/LessonsReadFailed'
import { LessonsTextScreen } from '../../lessons/LessonsTextScreen'
import { LessonsTitled } from '../../lessons/LessonsTitled'
import { NothingToRead } from '../../lessons/NothingToRead'
import { type OpenTextHandle, useOpenText } from '../../lessons/useOpenText'

function TextPage({ read }: { readonly read: TextRead }): ReactElement {
  switch (read.kind) {
    case 'notOpen':
      return <NothingToRead />
    case 'open':
      return <LessonsTextScreen key={read.text.id} text={read.text} />
    default: {
      const unreachable: never = read
      return unreachable
    }
  }
}

const textSkeletonGroups: LoadingSkeletonProps['groups'] = [['control', 'place-card', 'action']]

function TextAnswer({ text }: { readonly text: OpenTextHandle }): ReactElement | null {
  const { state, reread } = text
  switch (state.kind) {
    case 'loading':
      return null
    case 'refused':
      return (
        <LessonsTitled>
          <LessonsReadFailed refusal={state.refusal} onRetry={reread} />
        </LessonsTitled>
      )
    case 'read':
      return <TextPage read={state.read} />
    default: {
      const unreachable: never = state
      return unreachable
    }
  }
}

function TextRoute(): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const { textId } = Route.useParams()
  const text = useOpenText(apiClient, textId)
  const copy = usePlayerCopy()
  return (
    <LoadingSkeleton
      isLoading={text.state.kind === 'loading'}
      line={copy.chrome((catalog) => catalog.lessonsLoading())}
      groups={textSkeletonGroups}
      Frame={LessonsColumnTitled}
    >
      <TextAnswer text={text} />
    </LoadingSkeleton>
  )
}

export const Route = createFileRoute('/_signedIn/learn/texts/$textId')({
  component: TextRoute,
})
