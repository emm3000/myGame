import { en } from '@mygame/catalog'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { readFrames, readLearner, readPlacement } from '@/api/readApi'
import { TodayScreen } from './TodayScreen'

export const metadata: Metadata = { title: en.shellNavigationToday() }

export default async function TodayPage(): Promise<ReactElement> {
  const [learner, placement, frames] = await Promise.all([
    readLearner(),
    readPlacement().catch(() => 'failed' as const),
    readFrames().catch(() => 'failed' as const),
  ])
  return <TodayScreen learner={learner} placement={placement} frames={frames} />
}
