import type { Player } from '@mygame/contracts'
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
import { playerCopyOf } from '../copy/playerCopyOf'
import { LiveRegion } from '../design-system/LiveRegion'
import { AppShell } from '../shell/AppShell'
import { shellFrameOf } from '../shell/shellFrameOf'
import { dueCountOf } from '../town/dueCountOf'
import { registeredLabelsOf } from '../town/registeredLabelsOf'
import { TownContext } from '../town/TownContext'
import { useForgetAwayOnLeavingToday } from '../town/useForgetAwayOnLeavingToday'
import { useTown } from '../town/useTown'
import { useResendVerification } from '../verification/useResendVerification'

function SignedInTown({ player }: { readonly player: Player }): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const verification = useResendVerification(apiClient)
  const town = useTown(apiClient)
  const live = town.state.kind === 'live' ? town.state : undefined
  const pathname = useLocation({ select: (location) => location.pathname })
  useForgetAwayOnLeavingToday(pathname, town.forgetAway)
  const overview = live?.town.overview
  const { scaffold, chromePhase } = overview ?? player
  const copy = useMemo(() => playerCopyOf({ scaffold, chromePhase }), [scaffold, chromePhase])

  return (
    <TownContext value={town}>
      <PlayerCopyContext value={copy}>
        <AppShell
          player={player}
          verification={verification}
          town={overview}
          ringCountBefore={live?.registered.retainedWords?.countBefore}
          frame={shellFrameOf(pathname, town.state.kind)}
          dueCount={live === undefined ? 0 : dueCountOf(live.town)}
          spokenLines={
            <LiveRegion
              labels={live === undefined ? [] : registeredLabelsOf(copy, live.registered)}
              sequence={live?.readSequence ?? 0}
            />
          }
        >
          <Outlet />
        </AppShell>
      </PlayerCopyContext>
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
