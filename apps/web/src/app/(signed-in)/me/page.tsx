import { en } from '@mygame/catalog'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { readPlayer } from '@/api/readApi'
import { MeScreen } from './MeScreen'

export const metadata: Metadata = { title: en.shellNavigationMe() }

export default async function MePage(): Promise<ReactElement> {
  const { scaffold } = await readPlayer()
  return <MeScreen scaffold={scaffold} />
}
