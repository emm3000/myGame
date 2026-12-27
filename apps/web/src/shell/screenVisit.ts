let visitCount = 0

export const currentVisit = (): number => visitCount

export const leaveScreen = (): void => {
  visitCount += 1
}
