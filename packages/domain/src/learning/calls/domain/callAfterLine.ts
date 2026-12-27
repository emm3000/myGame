import type { Instant } from '#time/Instant'
import type { Call, CallUsage } from './Call'

const usageAfter = (earlier: CallUsage | undefined, latest: CallUsage): CallUsage =>
  earlier === undefined
    ? latest
    : {
        ...latest,
        promptTokens: earlier.promptTokens + latest.promptTokens,
        cachedTokens: earlier.cachedTokens + latest.cachedTokens,
        completionTokens: earlier.completionTokens + latest.completionTokens,
      }

export const callAfterLine = (
  call: Call,
  usage: CallUsage,
  isLast: boolean,
  writtenAt: Instant,
): Call => ({
  ...call,
  usage: usageAfter(call.usage, usage),
  finishedAt: call.finishedAt ?? (isLast ? writtenAt : undefined),
})
