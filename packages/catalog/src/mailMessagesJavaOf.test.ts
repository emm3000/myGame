import { describe, expect, it } from 'vitest'
import { mailMessagesJavaOf } from './mailMessagesJavaOf'

const verification = {
  'mail.verification.subject': 'Confirm your email',
  'mail.verification.text': 'Say "yes":\n\n{link}\n\nIt isn\'t \\ forever.',
}

const reset = { 'mail.reset.subject': 'Cambia tu contraseña' }

describe('mailMessagesJavaOf', () => {
  it('writes a message without arguments as a method of none', () => {
    const java = mailMessagesJavaOf({ en: verification, es: {} })

    expect(java).toContain(
      '    static String mailVerificationSubject() {\n      return "Confirm your email";\n    }\n',
    )
  })

  it('joins an argument into its text, with quotes, line breaks and backslashes escaped', () => {
    const java = mailMessagesJavaOf({ en: verification, es: {} })

    expect(java).toContain(
      '    static String mailVerificationText(String link) {\n      return "Say \\"yes\\":\\n\\n" + link + "\\n\\nIt isn\'t \\\\ forever.";\n    }\n',
    )
  })

  it('keeps each language in a class of its own', () => {
    const java = mailMessagesJavaOf({ en: verification, es: reset })

    expect(java.indexOf('Confirm your email')).toBeGreaterThan(java.indexOf('class En'))
    expect(java.indexOf('Confirm your email')).toBeLessThan(java.indexOf('class Es'))
    expect(java.indexOf('Cambia tu contraseña')).toBeGreaterThan(java.indexOf('class Es'))
  })

  it('leaves out every message that is not a mail', () => {
    const java = mailMessagesJavaOf({ en: { 'lessons.loading': 'Loading' }, es: {} })

    expect(java).not.toContain('Loading')
  })

  it('refuses an ICU form it does not write', () => {
    const plural = { 'mail.digest.text': '{count, plural, =1 {one} other {#}}' }

    expect(() => mailMessagesJavaOf({ en: plural, es: {} })).toThrow(/mail\.digest\.text/)
  })
})
