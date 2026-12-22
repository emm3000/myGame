import {
  type KeepGoingFrames,
  KeepGoingFramesSchema,
  type LearnerOverview,
  LearnerOverviewSchema,
  type OpenText,
  OpenTextSchema,
  type Placement,
  PlacementSchema,
  type Player,
  PlayerSchema,
  type Reviews,
  ReviewsSchema,
} from '@mygame/contracts'
import { cookies } from 'next/headers'
import { redirect } from 'next/navigation'
import { apiUrl } from './apiUrl'

async function ask(path: string): Promise<Response> {
  const playerCookies = await cookies()
  return fetch(`${apiUrl}${path}`, { headers: { cookie: playerCookies.toString() } })
}

async function readBody(response: Response, path: string): Promise<unknown> {
  if (response.status === 401) {
    redirect('/sign-in')
  }
  if (!response.ok) {
    throw new Error(`the api answered ${response.status} to ${path}`)
  }
  return response.json()
}

async function read(path: string): Promise<unknown> {
  return readBody(await ask(path), path)
}

export type Session = 'open' | 'none' | 'unknown'

export async function readSession(): Promise<Session> {
  const response = await ask('/auth/session').catch(() => undefined)
  if (response?.ok) {
    return 'open'
  }
  return response?.status === 401 ? 'none' : 'unknown'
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

export async function readReviews(): Promise<Reviews> {
  return ReviewsSchema.parse(await read('/reviews'))
}

export async function readText(textId: string): Promise<OpenText | undefined> {
  const path = `/texts/${encodeURIComponent(textId)}`
  const response = await ask(path)
  if (response.status === 404) {
    return undefined
  }
  return OpenTextSchema.parse(await readBody(response, path))
}
