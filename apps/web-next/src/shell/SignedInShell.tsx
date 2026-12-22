import type { ReactElement, ReactNode } from 'react'
import { readLearner, readPlayer } from '@/api/readApi'
import { PlayerCopyProvider } from '@/copy/PlayerCopyProvider'
import { ServerClockProvider } from '@/time/ServerClockProvider'
import { VoiceProvider } from '@/voice/VoiceProvider'
import { KeepFresh } from './KeepFresh'
import { Shell } from './Shell'

export async function SignedInShell({
  children,
}: {
  readonly children: ReactNode
}): Promise<ReactElement> {
  const [player, learner] = await Promise.all([readPlayer(), readLearner()])
  return (
    <PlayerCopyProvider scaffold={learner.scaffold} chromePhase={learner.chromePhase}>
      <KeepFresh readAt={learner.readAt} nextDueAt={learner.nextDueAt} />
      <ServerClockProvider readAt={learner.readAt}>
        <VoiceProvider>
          <Shell key={player.id} player={player} learner={learner}>
            {children}
          </Shell>
        </VoiceProvider>
      </ServerClockProvider>
    </PlayerCopyProvider>
  )
}
