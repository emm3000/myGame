import type { Call } from './Call'

const RESENDS_PER_CALL = 2

export const resendsLeftOf = ({
  replyCount,
  requestCount,
}: Pick<Call, 'replyCount' | 'requestCount'>): number =>
  Math.max(0, RESENDS_PER_CALL - (requestCount - replyCount))
