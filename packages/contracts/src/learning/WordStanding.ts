import { z } from 'zod'

export const WordStandingSchema = z.enum(['notStarted', 'recognize', 'recall', 'hold', 'retained'])
