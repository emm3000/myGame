import { fileURLToPath } from 'node:url'

export const recordContent = fileURLToPath(new URL('../recordContent/', import.meta.url))
