import { execFileSync } from 'node:child_process'
import { mkdirSync, writeFileSync } from 'node:fs'
import { dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { Client } from 'pg'
import { migratePostgres } from '#platform/infrastructure/persistence/migratePostgres'
import {
  recreateDatabase,
  siblingDatabaseUrl,
} from '#platform/infrastructure/persistence/recreateDatabase'
import { backendSittings } from './backendSittings'
import { dumpSchema } from './dumpSchema'
import { recordSittings } from './recordSittings'

const withClient = async (
  databaseUrl: string,
  work: (client: Client) => Promise<unknown>,
): Promise<void> => {
  const client = new Client({ connectionString: databaseUrl })
  await client.connect()
  try {
    await work(client)
  } finally {
    await client.end()
  }
}

const linesOnlyIn = (dump: string, other: string): string => {
  const known = new Set(other.split('\n'))
  return dump
    .split('\n')
    .filter((line) => !known.has(line))
    .join('\n')
}

const writeBackendFile = (path: string, text: string): void => {
  const file = fileURLToPath(
    new URL(`../../backend/app/src/test/resources/${path}`, import.meta.url),
  )
  mkdirSync(dirname(file), { recursive: true })
  writeFileSync(file, text)
}

const databaseUrl = process.env.DATABASE_URL
if (!databaseUrl || !['localhost', '127.0.0.1'].includes(new URL(databaseUrl).hostname)) {
  throw new Error('DATABASE_URL must name a Postgres on localhost')
}
const migratedUrl = siblingDatabaseUrl(databaseUrl, 'migrated')
const baselineUrl = siblingDatabaseUrl(databaseUrl, 'baseline')
await withClient(databaseUrl, async (maintenance) => {
  await recreateDatabase(maintenance, migratedUrl)
  await recreateDatabase(maintenance, baselineUrl)
})

await migratePostgres(migratedUrl)
const baseline = dumpSchema(migratedUrl)
await withClient(baselineUrl, (client) => client.query(baseline))
const rebuilt = dumpSchema(baselineUrl)
if (rebuilt !== baseline) {
  throw new Error(
    `V1 does not build the schema of Drizzle's migrations\nonly in Drizzle's:\n${linesOnlyIn(baseline, rebuilt)}\nonly in V1's:\n${linesOnlyIn(rebuilt, baseline)}`,
  )
}

const record = await recordSittings(migratedUrl, backendSittings)
const printedAt = execFileSync('git', ['merge-base', 'origin/trunk', 'HEAD'], { encoding: 'utf8' })
writeBackendFile('db/migration/V1__baseline.sql', baseline)
writeBackendFile('hono/record.json', `${JSON.stringify(record, null, 2)}\n`)
writeBackendFile('printed-at.txt', printedAt)
