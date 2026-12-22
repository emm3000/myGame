import type { ReactElement } from 'react'
import { readPlayer } from '@/api/readApi'
import { MeScreen } from './MeScreen'

export default async function MePage(): Promise<ReactElement> {
  const { scaffold } = await readPlayer()
  return <MeScreen scaffold={scaffold} />
}
