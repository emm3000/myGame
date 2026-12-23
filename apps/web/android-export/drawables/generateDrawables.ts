import { mkdirSync, writeFileSync } from 'node:fs'
import { dirname } from 'node:path'
import { wordDrawablesOf } from './wordDrawablesOf'

for (const drawable of wordDrawablesOf()) {
  mkdirSync(dirname(drawable.path), { recursive: true })
  writeFileSync(drawable.path, drawable.contents)
}
