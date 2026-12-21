import { type MessageFormatElement, TYPE } from '@formatjs/icu-messageformat-parser'
import { argumentUsesOf } from './argumentUsesOf'
import type { Catalogs } from './Catalogs'
import type { Messages } from './Messages'
import { functionNameOf, parsed } from './typeScriptOf'

const mailPrefix = 'mail.'

const pieceOf = (key: string, element: MessageFormatElement): string => {
  if (element.type === TYPE.literal) {
    return JSON.stringify(element.value)
  }
  if (element.type === TYPE.argument) {
    return element.value
  }
  throw new Error(`${key}: a mail holds only text and simple arguments`)
}

const methodOf = ([key, message]: [string, string]): string => {
  const elements = parsed(key, message)
  const text = elements.map((element) => pieceOf(key, element)).join(' + ')
  const names = [...new Set(argumentUsesOf(elements).map(({ name }) => name))]
  const parameters = names.map((name) => `String ${name}`).join(', ')
  return `
    static String ${functionNameOf(key)}(${parameters}) {
      return ${text};
    }
`
}

const classOf = (name: string, messages: Messages): string => {
  const methods = Object.entries(messages)
    .filter(([key]) => key.startsWith(mailPrefix))
    .sort(([left], [right]) => (left < right ? -1 : 1))
    .map(methodOf)
  return `
  static final class ${name} {

    private ${name}() {}
${methods.join('')}  }
`
}

export const mailMessagesJavaOf = ({ en, es }: Catalogs): string =>
  `package com.emm.mygame.backend.account.mail.infrastructure.catalog;

final class MailMessages {

  private MailMessages() {}
${classOf('En', en)}${classOf('Es', es)}}
`
