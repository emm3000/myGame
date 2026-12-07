import type { BuildingKind, TownOverview } from '@mygame/contracts'
import { useState } from 'react'
import type { ApiClient } from '../api/apiClient'
import { type RefusedTownAction, useTownAction } from '../town/useTownAction'

export interface BuildStart {
  readonly startingBuilding: BuildingKind | undefined
  readonly refused: RefusedTownAction<BuildingKind> | undefined
  readonly start: (building: BuildingKind) => void
}

export function useBuildStart(
  apiClient: ApiClient,
  adopt: (overview: TownOverview) => void,
  readAt: string,
): BuildStart {
  const starting = useTownAction<BuildingKind>(adopt, readAt)
  const [sentBuilding, setSentBuilding] = useState<BuildingKind>()
  return {
    startingBuilding: starting.isWaiting ? sentBuilding : undefined,
    refused: starting.refused,
    start: (building) => {
      if (!starting.isWaiting) {
        setSentBuilding(building)
      }
      starting.run(building, () => apiClient.startBuildingWork(building))
    },
  }
}
