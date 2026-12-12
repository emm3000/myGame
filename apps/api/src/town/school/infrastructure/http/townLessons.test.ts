import { PlayerSchema } from '@mygame/contracts'
import { describe, expect, it } from 'vitest'
import { townLessonsWorld, wordIds } from './townLessons.testSupport'

describe('the town route', () => {
  const world = townLessonsWorld()
  const { send, signUpWithATown, readTown, studyLessonOne } = world

  describe('the lessons on the town', () => {
    const lessonOneGlosses = ['hogar', 'escuela', 'trabajar', 'dinero', 'comida']

    it('answers lesson 1 on the town with its terms, no lemma and no skill before it is studied', async () => {
      const player = await signUpWithATown()

      const {
        lessons: [lessonOne],
        skills,
        lessonSlot,
      } = await readTown(player)

      expect({ lessonOne, skills, lessonSlot }).toEqual({
        lessonOne: {
          id: 'lesson-1',
          theme: 'A day in town',
          durationSeconds: 300,
          requiredSchoolLevel: 1,
          skill: { resource: 'money', ratePercent: 5 },
          isStudied: false,
          words: wordIds.map((wordId, index) => ({
            wordId,
            standing: 'notStarted',
            reading: null,
            support: { shown: 'beside', text: lessonOneGlosses[index], language: 'es' },
          })),
          enteringWordCount: wordIds.length,
        },
        skills: [],
        lessonSlot: null,
      })
    })

    it('marks a started lesson studied', async () => {
      const player = await studyLessonOne()

      const { lessons } = await readTown(player)

      expect(lessons.filter(({ isStudied }) => isStudied).map(({ id }) => id)).toEqual(['lesson-1'])
    })

    it("reads a started lesson's words", async () => {
      const player = await studyLessonOne()

      const { lessons } = await readTown(player)

      expect(lessons[0]?.words[1]).toEqual({
        wordId: 'lesson-1-2',
        standing: 'recognize',
        reading: {
          word: 'school',
          frame: [
            { text: "We're at ", support: null },
            { text: 'school', support: null },
            { text: '.', support: null },
          ],
        },
        support: { shown: 'beside', text: 'escuela', language: 'es' },
      })
    })

    it("reads a started lesson's words under none with their definitions", async () => {
      const player = await studyLessonOne()
      await send(player, 'PUT', '/player/scaffold', { scaffold: 'none' })

      const { lessons } = await readTown(player)

      expect(lessons[0]?.words[1]).toEqual({
        wordId: 'lesson-1-2',
        standing: 'recognize',
        reading: {
          word: 'school',
          frame: [
            { text: "We're at ", support: null },
            { text: 'school', support: null },
            { text: '.', support: null },
          ],
        },
        support: { shown: 'beside', text: 'a place where children go to learn', language: 'en' },
      })
    })

    it('answers the chrome Spanish to a new player under es', async () => {
      const player = await signUpWithATown()

      expect((await readTown(player)).chromePhase).toBe('scaffold')
    })

    it('answers on the town the scaffold and its version the session answers', async () => {
      const player = await signUpWithATown()
      await send(player, 'PUT', '/player/scaffold', { scaffold: 'none' })

      const session = PlayerSchema.parse(await (await send(player, 'GET', '/auth/session')).json())
      const town = await readTown(player)

      expect([town.scaffold, town.scaffoldVersion]).toEqual([
        session.scaffold,
        session.scaffoldVersion,
      ])
    })

    it('answers on the town the scaffold of the last change', async () => {
      const player = await signUpWithATown()

      await send(player, 'PUT', '/player/scaffold', { scaffold: 'none' })

      expect((await readTown(player)).scaffold).toBe('none')
    })

    it('answers the chrome English to a player under none', async () => {
      const player = await signUpWithATown()
      await send(player, 'PUT', '/player/scaffold', { scaffold: 'none' })

      expect((await readTown(player)).chromePhase).toBe('english')
    })

    it('reads nothing of an unstudied lesson', async () => {
      const player = await signUpWithATown()

      const { lessons } = await readTown(player)

      expect(
        lessons.flatMap(({ words }) => words).filter(({ reading }) => reading !== null),
      ).toEqual([])
    })
  })
})
