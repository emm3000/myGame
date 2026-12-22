import type { ReactElement } from 'react'
import { readText } from '@/api/readApi'
import { NothingToReadScreen } from '../../NothingToReadScreen'
import { TextScreen } from './TextScreen'

export default async function TextPage({
  params,
}: PageProps<'/learn/texts/[textId]'>): Promise<ReactElement> {
  const { textId } = await params
  const text = await readText(textId)
  if (text === undefined) {
    return <NothingToReadScreen />
  }
  return <TextScreen text={text} />
}
