import { z } from 'zod'

const TokenCountSchema = z.number().int().nonnegative()

export const serviceUsageShape = {
  modelId: z.string().min(1),
  promptId: z.string().min(1),
  servedModel: z.string().min(1),
  promptTokens: TokenCountSchema,
  cachedTokens: TokenCountSchema,
  completionTokens: TokenCountSchema,
}
