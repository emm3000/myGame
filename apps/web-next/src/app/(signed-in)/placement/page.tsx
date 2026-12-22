import type { ReactElement } from 'react'
import { readPlacement } from '@/api/readApi'
import { PlacementScreen } from './PlacementScreen'

export default async function PlacementPage(): Promise<ReactElement> {
  return <PlacementScreen placement={await readPlacement()} />
}
