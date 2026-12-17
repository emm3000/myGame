import { z } from 'zod'

export const InstantSchema = z.iso.datetime()

export const DurationSecondsSchema = z.number().int().nonnegative()

export const WholeCountSchema = z.number().int().nonnegative()
