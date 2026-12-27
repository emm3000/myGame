const FEWEST_REPLIES = 3

const MOST_REPLIES = 6

export const isLastLine = (replyCount: number, isEveryPhraseSaid: boolean): boolean =>
  replyCount >= MOST_REPLIES || (replyCount >= FEWEST_REPLIES && isEveryPhraseSaid)
