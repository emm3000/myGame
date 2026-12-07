import type { TownNewsItem } from '@mygame/contracts'

const achievements: Readonly<Record<TownNewsItem['kind'], boolean>> = {
  buildingWorkFinished: true,
  lessonStudied: true,
  skillEarned: true,
  becameCity: true,
  buildingWorkStopped: false,
  lessonStopped: false,
  hiringDelivered: false,
  hiringStopped: false,
  jobBack: false,
  jobCalledBack: false,
  cleanUpDone: false,
  cleanUpFailed: false,
}

export const isAchievement = ({ kind }: TownNewsItem): boolean => achievements[kind]
