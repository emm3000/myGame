import { en } from '@mygame/catalog'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { readPlacement } from '@/api/readApi'
import { PlacementScreen } from './PlacementScreen'

export const metadata: Metadata = { title: en.placementTitle() }

export default async function PlacementPage(): Promise<ReactElement> {
  return <PlacementScreen placement={await readPlacement()} />
}
