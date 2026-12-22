import type { ReactElement, ReactNode } from 'react'
import { readLearner, readPlayer } from '@/api/readApi'
import { PlayerCopyProvider } from '@/copy/PlayerCopyProvider'
import { KeepFresh } from '@/shell/KeepFresh'
import { Shell } from '@/shell/Shell'
import { ServerClockProvider } from '@/time/ServerClockProvider'
import { VoiceProvider } from '@/voice/VoiceProvider'

export default async function SignedInLayout({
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
