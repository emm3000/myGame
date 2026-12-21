import { cpSync, rmSync } from 'node:fs'

export const replaceFolder = (source: string, copy: string): void => {
  rmSync(copy, { recursive: true, force: true })
  cpSync(source, copy, { recursive: true })
}
