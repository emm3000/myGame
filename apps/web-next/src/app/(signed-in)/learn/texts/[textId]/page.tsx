import { en } from '@mygame/catalog'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { readText } from '@/api/readApi'
import { NothingToReadScreen } from '../../NothingToReadScreen'
import { TextScreen } from './TextScreen'

export async function generateMetadata({
  params,
}: PageProps<'/learn/texts/[textId]'>): Promise<Metadata> {
  const { textId } = await params
  const text = await readText(textId).catch(() => undefined)
  return { title: text?.title ?? en.shellNavigationLearn() }
}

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
