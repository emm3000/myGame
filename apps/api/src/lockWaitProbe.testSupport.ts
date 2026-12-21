import { Client } from 'pg'

type Contender<Answer> = {
  readonly openConnection: () => Promise<unknown>
  readonly start: () => Promise<Answer>
  readonly lockQueries: ReadonlyArray<string>
}

type Contention<Answer> = {
  readonly hasWaited: boolean
  readonly answer: Promise<Answer>
}

const lockWaitMilliseconds = 1_800

export const playerLockQuery = 'select "id" from "players" %for no key update'

const isWaitingOnALock = async (
  observer: Client,
  lockQueries: ReadonlyArray<string>,
): Promise<boolean> => {
  const probe = await observer.query<{ waiting: boolean }>(
    `SELECT pg_sleep(0.01), EXISTS (
       SELECT 1 FROM pg_stat_activity
       WHERE datname = current_database()
         AND pid <> pg_backend_pid()
         AND wait_event_type = 'Lock'
         AND query ILIKE ANY($1::text[])
     ) AS waiting`,
    [lockQueries],
  )
  return probe.rows[0]?.waiting === true
}

const waitsOnALock = async (
  observer: Client,
  answer: Promise<unknown>,
  lockQueries: ReadonlyArray<string>,
): Promise<boolean> => {
  let hasSettled = false
  const settle = (): void => {
    hasSettled = true
  }
  void answer.then(settle, settle)
  const deadline = performance.now() + lockWaitMilliseconds
  while (performance.now() < deadline) {
    if (await isWaitingOnALock(observer, lockQueries)) {
      return true
    }
    if (hasSettled) {
      return false
    }
  }
  throw new Error(
    `The contender neither waited on a lock nor finished in ${lockWaitMilliseconds} ms`,
  )
}

export const startContender = async <Answer>({
  openConnection,
  start,
  lockQueries,
}: Contender<Answer>): Promise<Contention<Answer>> => {
  const observer = new Client({ connectionString: process.env.DATABASE_URL })
  await observer.connect()
  try {
    await openConnection()
    const answer = start()
    return { hasWaited: await waitsOnALock(observer, answer, lockQueries), answer }
  } finally {
    await observer.end()
  }
}
