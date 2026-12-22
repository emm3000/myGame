import { notFound } from 'next/navigation'
import type { ReactElement } from 'react'
import { readText } from '@/api/readApi'
import { TextScreen } from './TextScreen'

export default async function TextPage({
  params,
}: PageProps<'/learn/texts/[textId]'>): Promise<ReactElement> {
  const { textId } = await params
  const text = await readText(textId)
  if (text === undefined) {
    notFound()
  }
  return <TextScreen text={text} />
}
