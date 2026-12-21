import { cpSync, existsSync, rmSync } from 'node:fs'

export const replaceFolder = (source: string, copy: string): void => {
  if (!existsSync(source)) {
    throw new Error(`${source} does not exist`)
  }
  rmSync(copy, { recursive: true, force: true })
  cpSync(source, copy, { recursive: true })
}
