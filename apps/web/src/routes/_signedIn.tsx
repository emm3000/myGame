import type { LearnerOverview, Player } from '@mygame/contracts'
import {
  createFileRoute,
  Outlet,
  redirect,
  useLocation,
  useRouter,
  useRouterState,
} from '@tanstack/react-router'
import { type ReactElement, useMemo } from 'react'
import { PlayerContext } from '../auth/PlayerContext'
import { SessionReadFailedScreen } from '../auth/SessionReadFailedScreen'
import { useSignedOutCopy } from '../auth/useSignedOutCopy'
import { PlayerCopyContext } from '../copy/PlayerCopyContext'
import { type CopyLanguage, playerCopyOf } from '../copy/playerCopyOf'
import { dueCountOf } from '../learner/dueCountOf'
import { LearnerContext } from '../learner/LearnerContext'
import { useLearner } from '../learner/useLearner'
import { AppShell } from '../shell/AppShell'
import { SpokenLines } from '../shell/SpokenLines'
import { shellFrameOf } from '../shell/shellFrameOf'
import { TownContext } from '../town/TownContext'
import { useForgetAwayOnLeavingToday } from '../town/useForgetAwayOnLeavingToday'
import { useTown } from '../town/useTown'
import { useResendVerification } from '../verification/useResendVerification'

const newestLanguageOf = (player: Player, learner: LearnerOverview | undefined): CopyLanguage =>
  learner === undefined || learner.scaffoldVersion < player.scaffoldVersion ? player : learner

function SignedInTown({ player }: { readonly player: Player }): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const verification = useResendVerification(apiClient)
  const town = useTown(apiClient)
  const learner = useLearner(apiClient)
  const live = town.state.kind === 'live' ? town.state : undefined
  const pathname = useLocation({ select: (location) => location.pathname })
  useForgetAwayOnLeavingToday(pathname, town.forgetAway)
  const learnerRead = learner.state.kind === 'read' ? learner.state : undefined
  const overview = learnerRead?.learner.overview
  const { scaffold, chromePhase } = newestLanguageOf(player, overview)
  const copy = useMemo(() => playerCopyOf({ scaffold, chromePhase }), [scaffold, chromePhase])

  return (
    <TownContext value={town}>
      <LearnerContext value={learner}>
        <PlayerCopyContext value={copy}>
          <AppShell
            player={player}
            verification={verification}
            town={live?.town.overview}
            retainedWords={overview?.learning.retainedWords ?? null}
            ringCountBefore={learnerRead?.retainedRise?.countBefore}
            frame={shellFrameOf(pathname, town.state.kind)}
            dueCount={overview === undefined ? 0 : dueCountOf(overview)}
            spokenLines={<SpokenLines copy={copy} town={live} learner={learnerRead} />}
          >
            <Outlet />
          </AppShell>
        </PlayerCopyContext>
      </LearnerContext>
    </TownContext>
  )
}

function SessionReadFailed(): ReactElement {
  const router = useRouter()
  const isRetrying = useRouterState({ select: (state) => state.isLoading })
  const copy = useSignedOutCopy()
  return (
    <SessionReadFailedScreen
      copy={copy}
      isRetrying={isRetrying}
      onRetry={() => router.invalidate()}
    />
  )
}

function SignedInLayout(): ReactElement {
  const { session } = Route.useRouteContext()
  return session === 'unreachable' ? (
    <SessionReadFailed />
  ) : (
    <PlayerContext value={session}>
      <SignedInTown player={session} />
    </PlayerContext>
  )
}

export const Route = createFileRoute('/_signedIn')({
  ssr: false,
  beforeLoad: async ({ context }) => {
    const session = await context.apiClient.currentPlayer()
    if (session === undefined) {
      throw redirect({ to: '/sign-in' })
    }
    return { session }
  },
  component: SignedInLayout,
})
