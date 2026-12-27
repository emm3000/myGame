import type { Call } from './Call'
import type { CallTurn } from './CallTurn'
import type { SentReply } from './callAfterReply'
import { isGoodbyeDue } from './isGoodbyeDue'
import type { Story } from './Story'
import { unitsAskedFor } from './unitsAskedFor'

export const callTurnOf = (call: Call, { reply, exchanges }: SentReply, story: Story): CallTurn => {
  const units = unitsAskedFor(call, story)
  return {
    storyId: call.storyId,
    phrases: units.map(({ forms }) => forms[0]),
    unsaid: units
      .filter(({ wordId }) => !call.saidWordIds.includes(wordId))
      .map(({ forms }) => forms[0]),
    exchanges,
    reply,
    isLast: isGoodbyeDue(call),
  }
}
