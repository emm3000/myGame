import { execFileSync } from 'node:child_process'
import { flywayBaselineOf } from './flywayBaselineOf'

const postgresImage =
  'mirror.gcr.io/library/postgres:18.6@sha256:e3d24f6906d0760bf4da0dae872415391ededefad23fd471c47dc53b0ddf3c42'

const hostSeenFromContainer = 'host.docker.internal'

export const dumpSchema = (databaseUrl: string): string => {
  const url = new URL(databaseUrl)
  url.hostname = hostSeenFromContainer
  const container = ['run', '--rm', `--add-host=${hostSeenFromContainer}:host-gateway`]
  const dump = ['pg_dump', '--schema-only', '--no-owner', '--no-privileges']
  return flywayBaselineOf(
    execFileSync(
      'docker',
      [...container, postgresImage, ...dump, '--exclude-schema=drizzle', `--dbname=${url.href}`],
      { encoding: 'utf8' },
    ),
  )
}
