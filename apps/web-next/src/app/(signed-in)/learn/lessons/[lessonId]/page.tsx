import { en } from '@mygame/catalog'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { readLearner } from '@/api/readApi'
import { NothingToReadScreen } from '../../NothingToReadScreen'
import { LessonWordsScreen } from './LessonWordsScreen'
import { lessonWordsOf } from './lessonWordsOf'

export async function generateMetadata({
  params,
}: PageProps<'/learn/lessons/[lessonId]'>): Promise<Metadata> {
  const { lessonId } = await params
  const learner = await readLearner().catch(() => undefined)
  const lesson = learner && lessonWordsOf(learner, lessonId)
  return { title: lesson ? en.lessonsLessonTitle(lesson) : en.shellNavigationLearn() }
}

export default async function LessonPage({
  params,
}: PageProps<'/learn/lessons/[lessonId]'>): Promise<ReactElement> {
  const { lessonId } = await params
  const learner = await readLearner()
  const lesson = lessonWordsOf(learner, lessonId)
  if (lesson === undefined) {
    return <NothingToReadScreen />
  }
  return <LessonWordsScreen lesson={lesson} nextStep={learner.nextStep} />
}
