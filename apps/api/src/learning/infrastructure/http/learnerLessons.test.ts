import { PlayerSchema } from '@mygame/contracts'
import { describe, expect, it } from 'vitest'
import { learningWorld, lemmaOf, wordIds } from './learningRoutes.testSupport'

describe('the lessons on the learner read', () => {
  const { send, signUp, readLearner, studyLessonOne } = learningWorld()

  const lessonOneGlosses = ['hogar', 'escuela', 'trabajar', 'dinero', 'comida']

  const schoolFrame = [
    { text: "We're at ", support: null, isReadWord: false },
    { text: 'school', support: null, isReadWord: true },
    { text: '.', support: null, isReadWord: false },
  ]

  it('answers lesson 1 with its glosses and no reading before it is studied', async () => {
    const player = await signUp()

    const {
      lessons: [lessonOne],
    } = await readLearner(player)

    expect(lessonOne).toEqual({
      id: 'lesson-1',
      theme: 'At home and at work',
      topic: 'dayToDay',
      isStudied: false,
      isRetained: false,
      words: wordIds.map((wordId, index) => ({
        wordId,
        word: lemmaOf(wordId),
        standing: 'notStarted',
        reading: null,
        support: { shown: 'beside', text: lessonOneGlosses[index], language: 'es' },
      })),
      enteringWordCount: wordIds.length,
    })
  })

  it('marks a started lesson studied', async () => {
    const player = await studyLessonOne()

    const { lessons } = await readLearner(player)

    expect(lessons.filter(({ isStudied }) => isStudied).map(({ id }) => id)).toEqual(['lesson-1'])
  })

  it("reads a started lesson's word in its frame, its own span marked", async () => {
    const player = await studyLessonOne()

    const { lessons } = await readLearner(player)

    expect(lessons[0]?.words[1]).toEqual({
      wordId: 'lesson-1-2',
      word: 'school',
      standing: 'recognize',
      reading: { word: 'school', frame: schoolFrame },
      support: { shown: 'beside', text: 'escuela', language: 'es' },
    })
  })

  it("supports a started lesson's word with its definition under none", async () => {
    const player = await studyLessonOne()
    await send(player, 'PUT', '/player/scaffold', { scaffold: 'none' })

    const { lessons } = await readLearner(player)

    expect(lessons[0]?.words[1]?.support).toEqual({
      shown: 'beside',
      text: 'a place where children go to learn',
      language: 'en',
    })
  })

  it('reads nothing of an unstudied lesson', async () => {
    const player = await signUp()

    const { lessons } = await readLearner(player)

    expect(lessons.flatMap(({ words }) => words).filter(({ reading }) => reading !== null)).toEqual(
      [],
    )
  })

  it('answers the scaffold, its version and the chrome phase the session answers', async () => {
    const player = await signUp()
    await send(player, 'PUT', '/player/scaffold', { scaffold: 'none' })

    const session = PlayerSchema.parse(await (await send(player, 'GET', '/auth/session')).json())
    const learner = await readLearner(player)

    expect([learner.scaffold, learner.scaffoldVersion, learner.chromePhase]).toEqual([
      'none',
      session.scaffoldVersion,
      'english',
    ])
  })
})
