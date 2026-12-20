import { Client } from 'pg'
import type { TestProject } from 'vitest/node'
import { migratePostgres } from './src/platform/infrastructure/persistence/migratePostgres'
import {
  recreateDatabase,
  siblingDatabaseUrl,
} from './src/platform/infrastructure/persistence/recreateDatabase'

declare module 'vitest' {
  export interface ProvidedContext {
    workerDatabaseUrls: ReadonlyArray<string>
  }
}

export async function setup(project: TestProject): Promise<void> {
  const databaseUrl = process.env.DATABASE_URL
  if (!databaseUrl) {
    throw new Error('DATABASE_URL is not set')
  }
  const templateUrl = siblingDatabaseUrl(databaseUrl, 'template')
  const workerDatabaseUrls = Array.from({ length: project.config.maxWorkers }, (_, index) =>
    siblingDatabaseUrl(databaseUrl, `worker_${index + 1}`),
  )
  const maintenance = new Client({ connectionString: databaseUrl })
  await maintenance.connect()
  try {
    await recreateDatabase(maintenance, templateUrl)
    await migratePostgres(templateUrl)
    for (const workerDatabaseUrl of workerDatabaseUrls) {
      await recreateDatabase(maintenance, workerDatabaseUrl, templateUrl)
    }
  } finally {
    await maintenance.end()
  }
  project.provide('workerDatabaseUrls', workerDatabaseUrls)
}
