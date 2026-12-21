import { describe, expect, it } from 'vitest'
import { Argon2PasswordHasher } from './Argon2PasswordHasher'

const writtenByJava =
  '$argon2id$v=19$m=19456,t=2,p=1$b2k7EY4wAHHygV0L7jbJ1w$qqETfphKzyfxfN2WWE0Pgwc60mipZDp+gRcOBpbBY6w'

describe('Argon2PasswordHasher', () => {
  it('hashes a password with Argon2id at 19 MiB, two passes and one lane', async () => {
    const passwords = new Argon2PasswordHasher()

    expect(await passwords.hashOf('hierro-y-lana')).toMatch(/^\$argon2id\$v=19\$m=19456,t=2,p=1\$/)
  })

  it('matches the password a hash was made from', async () => {
    const passwords = new Argon2PasswordHasher()
    const storedHash = await passwords.hashOf('hierro-y-lana')

    expect(await passwords.matches(storedHash, 'hierro-y-lana')).toBe(true)
  })

  it('refuses another password against a hash', async () => {
    const passwords = new Argon2PasswordHasher()
    const storedHash = await passwords.hashOf('hierro-y-lana')

    expect(await passwords.matches(storedHash, 'lana-y-hierro')).toBe(false)
  })

  it('refuses any password when no hash is stored', async () => {
    const passwords = new Argon2PasswordHasher()

    expect(await passwords.matches(undefined, 'hierro-y-lana')).toBe(false)
  })

  it('matches the accented password of a hash Java wrote', async () => {
    const passwords = new Argon2PasswordHasher()

    expect(await passwords.matches(writtenByJava, 'contraseña-de-prueba-ñ-😀')).toBe(true)
  })

  it('refuses another password against a hash Java wrote', async () => {
    const passwords = new Argon2PasswordHasher()

    expect(await passwords.matches(writtenByJava, 'contrasena-de-prueba-n-😀')).toBe(false)
  })
})
