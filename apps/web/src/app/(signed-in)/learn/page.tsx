import { en } from '@mygame/catalog'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { readLearner, readPlacement } from '@/api/readApi'
import { LearnScreen } from './LearnScreen'

export const metadata: Metadata = { title: en.shellNavigationLearn() }

export default async function LearnPage(): Promise<ReactElement> {
  const [learner, placement] = await Promise.all([
    readLearner(),
    readPlacement().catch(() => 'failed' as const),
  ])
  return <LearnScreen learner={learner} placement={placement} />
}
