import { createFileRoute, Outlet, redirect, useLocation } from '@tanstack/react-router'
import { type ReactElement, useMemo } from 'react'
import { PlayerCopyContext } from '../copy/PlayerCopyContext'
import { playerCopyOf } from '../copy/playerCopyOf'
import { LiveRegion } from '../design-system/LiveRegion'
import { spokenLineOf } from '../design-system/spokenLineOf'
import { AppShell } from '../shell/AppShell'
import { shellFrameOf } from '../shell/shellFrameOf'
import { dueCountOf } from '../town/dueCountOf'
import { lessonFinishLineOf } from '../town/lessonFinishLineOf'
import { registeredLineOf } from '../town/registeredLineOf'
import { TownContext } from '../town/TownContext'
import { useForgetAwayOnLeavingToday } from '../town/useForgetAwayOnLeavingToday'
import { useLessonFinish } from '../town/useLessonFinish'
import { useTown } from '../town/useTown'
import { useResendVerification } from '../verification/useResendVerification'

function SignedInLayout(): ReactElement {
  const { apiClient, player } = Route.useRouteContext()
  const verification = useResendVerification(apiClient)
  const town = useTown(apiClient)
  const live = town.state.kind === 'live' ? town.state : undefined
  const pathname = useLocation({ select: (location) => location.pathname })
  useForgetAwayOnLeavingToday(pathname, town.forgetAway)
  const overview = live?.town.overview
  const finish = useLessonFinish(overview)
  const { scaffold, chromePhase } = overview ?? player
  const copy = useMemo(() => playerCopyOf({ scaffold, chromePhase }), [scaffold, chromePhase])

  const finishLine =
    overview === undefined || finish.lessonId === undefined
      ? ''
      : spokenLineOf(lessonFinishLineOf(copy, overview, finish.lessonId))

  return (
    <TownContext value={town}>
      <PlayerCopyContext value={copy}>
        <AppShell
          player={player}
          verification={verification}
          town={overview}
          ringCountBefore={live?.registered.retainedWords?.countBefore}
          frame={shellFrameOf(pathname, town.state.kind === 'noTown')}
          dueCount={live === undefined ? 0 : dueCountOf(live.town)}
          spokenLines={
            <>
              <LiveRegion line={finishLine} sequence={finish.sequence} />
              <LiveRegion
                line={live === undefined ? '' : registeredLineOf(copy, live.registered)}
                sequence={live?.readSequence ?? 0}
              />
            </>
          }
        >
          <Outlet />
        </AppShell>
      </PlayerCopyContext>
    </TownContext>
  )
}

export const Route = createFileRoute('/_signedIn')({
  ssr: false,
  beforeLoad: async ({ context }) => {
    const player = await context.apiClient.currentPlayer()
    if (player === undefined) {
      throw redirect({ to: '/sign-in' })
    }
    return { player }
  },
  component: SignedInLayout,
})
