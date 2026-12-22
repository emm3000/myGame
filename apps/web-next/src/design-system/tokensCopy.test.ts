import { readFile } from 'node:fs/promises'
import { join } from 'node:path'
import { expect, it } from 'vitest'

const appsFolder = join(import.meta.dirname, '../../..')

it("holds the same tokens as apps/web, which Android's values are written from", async () => {
  const source = await readFile(join(appsFolder, 'web/src/design/tokens.ts'), 'utf8')
  const copy = await readFile(join(appsFolder, 'web-next/src/design-system/tokens.ts'), 'utf8')

  expect(copy).toBe(source)
})
