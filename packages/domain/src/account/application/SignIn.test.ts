import { describe, expect, it } from 'vitest'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import { inMemoryUnitOfWork } from '#platform/testing/inMemoryUnitOfWork'
import { err } from '#Result'
import { Instant } from '#time/Instant'
import type { AccountStores } from '../domain/AccountStores'
import type { Accounts } from '../domain/Accounts'
import type { PasswordHasher } from '../domain/PasswordHasher'
import type { Sessions } from '../domain/Sessions'
import { MemoryAccountTokens } from '../testing/MemoryAccountTokens'
import { signedUpAccountsOf } from '../testing/signedUpAccountsOf'
import { SignIn } from './SignIn'

type HashCheck = {
  readonly storedHash: string | undefined
  readonly password: string
}

const recordingPasswords = (checks: Array<HashCheck>): PasswordHasher => ({
  hashOf: async (password) => `hash-of-${password}`,
  matches: async (storedHash, password) => {
    checks.push({ storedHash, password })
    return false
  },
})

const inertSessions: Sessions = {
  openSession: async () => {},
  renewSession: async () => undefined,
  closeSession: async () => {},
  closeSessionsOf: async () => {},
}

const matchingAfter = (duringCheck: () => Promise<void>): PasswordHasher => ({
  hashOf: async (password) => `hash-of-${password}`,
  matches: async () => {
    await duringCheck()
    return true
  },
})

const unitOver = (accounts: Accounts): UnitOfWork<AccountStores> =>
  inMemoryUnitOfWork({
    accounts,
    accountTokens: new MemoryAccountTokens(),
    sessions: inertSessions,
  })

const signInOver = (unitOfWork: UnitOfWork<AccountStores>, passwords: PasswordHasher): SignIn =>
  new SignIn({
    unitOfWork,
    clock: { now: () => Instant.fromEpochMilliseconds(0) },
    passwords,
    sessionTokens: { newToken: () => 'session-token' },
  })

const signInWith = (
  passwords: PasswordHasher,
  accounts: Accounts = signedUpAccountsOf(['player-1']),
): SignIn => signInOver(unitOver(accounts), passwords)

describe('SignIn', () => {
  it('makes an unknown email still pay one hash check', async () => {
    const checks: Array<HashCheck> = []

    await signInWith(recordingPasswords(checks)).execute({
      email: 'stranger@example.com',
      password: 'guess',
    })

    expect(checks).toEqual([{ storedHash: undefined, password: 'guess' }])
  })

  it('makes a known email with a wrong password pay one hash check', async () => {
    const checks: Array<HashCheck> = []

    await signInWith(recordingPasswords(checks)).execute({
      email: 'player-1@example.com',
      password: 'guess',
    })

    expect(checks).toEqual([{ storedHash: 'argon2id-hash', password: 'guess' }])
  })

  it('makes a password reset while it was checked pay one hash check', async () => {
    const accounts = signedUpAccountsOf(['player-1'])
    let checks = 0
    const passwords = matchingAfter(async () => {
      checks += 1
      await accounts.storePasswordHash('player-1', 'reset-hash')
    })

    await signInWith(passwords, accounts).execute({
      email: 'player-1@example.com',
      password: 'old-password',
    })

    expect(checks).toBe(1)
  })

  it('checks the password while no unit of work is open', async () => {
    const unit = unitOver(signedUpAccountsOf(['player-1']))
    let openUnits = 0
    const openUnitsAtCheck: Array<number> = []
    const countingUnit: UnitOfWork<AccountStores> = {
      transact: async (work) => {
        openUnits += 1
        const outcome = await unit.transact(work)
        openUnits -= 1
        return outcome
      },
    }
    const passwords = matchingAfter(async () => {
      openUnitsAtCheck.push(openUnits)
    })

    await signInOver(countingUnit, passwords).execute({
      email: 'player-1@example.com',
      password: 'old-password',
    })

    expect(openUnitsAtCheck).toEqual([0])
  })

  it('refuses a password reset while it was checked', async () => {
    const accounts = signedUpAccountsOf(['player-1'])
    const passwords = matchingAfter(() => accounts.storePasswordHash('player-1', 'reset-hash'))

    const signedIn = await signInWith(passwords, accounts).execute({
      email: 'player-1@example.com',
      password: 'old-password',
    })

    expect(signedIn).toEqual(err({ kind: 'InvalidCredentials' }))
  })

  it('refuses a player who is gone once the password is checked', async () => {
    const stored = signedUpAccountsOf(['player-1'])
    let isGone = false
    const accounts: Accounts = {
      ...stored,
      credentialsOf: async (email) => (isGone ? undefined : stored.credentialsOf(email)),
    }
    const passwords = matchingAfter(async () => {
      isGone = true
    })

    const signedIn = await signInWith(passwords, accounts).execute({
      email: 'player-1@example.com',
      password: 'old-password',
    })

    expect(signedIn).toEqual(err({ kind: 'InvalidCredentials' }))
  })
})
