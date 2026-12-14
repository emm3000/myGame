import { describe, expect, it } from 'vitest'
import { shippedCurriculum } from '#content/infrastructure/json/shippedCurriculum.testSupport'
import { learningWorld, runSql } from '#learning/infrastructure/http/learningRoutes.testSupport'

const placedOutAt = '2026-11-10T08:55:00.000Z'

describe('the placement on the learner read', () => {
  const { signUpWithATown, readLearner } = learningWorld()

  describe('the support level of a placed-out word', () => {
    const { chromeLessonCount } = shippedCurriculum

    it('reads a word of a lesson past the chrome on tap once its band is placed out', async () => {
      const player = await signUpWithATown()
      await runSql(
        `INSERT INTO placements (player_id, kind, decided_at) SELECT id, 'taken', '${placedOutAt}' FROM players`,
      )
      await runSql(
        `INSERT INTO placement_scores (player_id, band, score, taken_at) SELECT id, 1, 29, '${placedOutAt}' FROM players`,
      )

      const pastChrome = (await readLearner(player)).lessons[chromeLessonCount]

      expect(pastChrome?.words[0]?.support?.shown).toBe('onTap')
    })
  })
})
