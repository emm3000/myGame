const minuteMs = 60_000
const secondMs = 1000
const lastMinuteSeconds = 60

export function countdownRepaintDelayMsOf(nearestSeconds: number): number {
  const countdownDelayMs =
    nearestSeconds <= lastMinuteSeconds ? secondMs : (nearestSeconds - lastMinuteSeconds) * secondMs
  return Math.min(minuteMs, countdownDelayMs)
}
