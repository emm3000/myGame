import {
  type KeepGoingFrames,
  KeepGoingFramesSchema,
  type LearnerOverview,
  LearnerOverviewSchema,
  type Placement,
  PlacementSchema,
  type Player,
  PlayerSchema,
} from '@mygame/contracts'
import { cookies } from 'next/headers'
import { redirect } from 'next/navigation'
import { apiUrl } from './apiUrl'

async function read(path: string): Promise<unknown> {
  const playerCookies = await cookies()
  const response = await fetch(`${apiUrl}${path}`, {
    headers: { cookie: playerCookies.toString() },
  })
  if (response.status === 401) {
    redirect('/sign-in')
  }
  if (!response.ok) {
    throw new Error(`the api answered ${response.status} to ${path}`)
  }
  return response.json()
}

export async function readPlayer(): Promise<Player> {
  return PlayerSchema.parse(await read('/auth/session'))
}

export async function readLearner(): Promise<LearnerOverview> {
  return LearnerOverviewSchema.parse(await read('/learner'))
}

export async function readPlacement(): Promise<Placement> {
  return PlacementSchema.parse(await read('/placement'))
}

export async function readFrames(): Promise<KeepGoingFrames> {
  return KeepGoingFramesSchema.parse(await read('/frames'))
}
