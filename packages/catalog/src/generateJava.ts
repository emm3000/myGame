import { mkdirSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import en from '../en.json'
import es from '../es.json'
import { mailMessagesJavaOf } from './mailMessagesJavaOf'
import { repositoryRoot } from './repositoryRoot'

const path = join(
  repositoryRoot,
  'apps/backend/app/src/main/java/com/emm/mygame/backend/account/mail/infrastructure/catalog/MailMessages.java',
)
mkdirSync(dirname(path), { recursive: true })
writeFileSync(path, mailMessagesJavaOf({ en, es }))
