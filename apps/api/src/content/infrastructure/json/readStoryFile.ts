import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { type StoryContent, StoryContentSchema } from '@mygame/contracts'

export const readStoryFile = (directory: string): StoryContent => {
  const path = join(directory, 'calls', 'the-demo-moved.json')
  try {
    return StoryContentSchema.parse(JSON.parse(readFileSync(path, 'utf8')))
  } catch (cause) {
    throw new Error(`Story file ${path} is malformed`, { cause })
  }
}
