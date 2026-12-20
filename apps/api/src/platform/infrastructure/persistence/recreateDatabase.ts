import type { Client } from 'pg'

const databaseNameOf = (databaseUrl: string): string => new URL(databaseUrl).pathname.slice(1)

export const siblingDatabaseUrl = (databaseUrl: string, suffix: string): string => {
  const url = new URL(databaseUrl)
  url.pathname = `${url.pathname}_${suffix}`
  return url.href
}

export const recreateDatabase = async (
  maintenance: Client,
  databaseUrl: string,
  templateUrl?: string,
): Promise<void> => {
  const database = maintenance.escapeIdentifier(databaseNameOf(databaseUrl))
  const template = templateUrl
    ? ` TEMPLATE ${maintenance.escapeIdentifier(databaseNameOf(templateUrl))}`
    : ''
  await maintenance.query(`DROP DATABASE IF EXISTS ${database} WITH (FORCE)`)
  await maintenance.query(`CREATE DATABASE ${database}${template}`)
}
