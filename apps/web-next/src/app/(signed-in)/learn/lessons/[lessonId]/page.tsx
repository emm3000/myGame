import { notFound } from 'next/navigation'
import type { ReactElement } from 'react'
import { readLearner } from '@/api/readApi'
import { LessonWordsScreen } from './LessonWordsScreen'
import { lessonWordsOf } from './lessonWordsOf'

export default async function LessonPage({
  params,
}: PageProps<'/learn/lessons/[lessonId]'>): Promise<ReactElement> {
  const { lessonId } = await params
  const learner = await readLearner()
  const lesson = lessonWordsOf(learner, lessonId)
  if (lesson === undefined) {
    notFound()
  }
  return <LessonWordsScreen lesson={lesson} nextStep={learner.nextStep} />
}
