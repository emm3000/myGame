'use client'
import type { Scaffold } from '@mygame/contracts'
import { type ReactElement, useState } from 'react'
import { AccountForm } from '@/account/AccountForm'
import { AccountPanel } from '@/account/AccountPanel'
import { EmailField } from '@/account/EmailField'
import { type Refusal, signUp } from '@/api/sendApi'
import { refusalLineOf } from '@/copy/refusalLineOf'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { lineLabelOf } from '@/design-system/lineLabelOf'
import { TextField } from '@/design-system/TextField'
import { TextLink } from '@/design-system/TextLink'
import { useOpenSession } from '../useOpenSession'
import { HelpLanguageChoice } from './HelpLanguageChoice'
import { mistakesOf } from './mistakesOf'
import { placeOf, type RefusalPlace } from './placeOf'

export function SignUpScreen(): ReactElement {
  const { catalog, language } = useSignedOutCopy()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [pickedScaffold, setPickedScaffold] = useState<Scaffold>()
  const [mistakes, setMistakes] = useState<ReadonlyArray<Refusal>>([])
  const scaffold = pickedScaffold ?? (language === 'es' ? 'es' : 'none')
  const request = { email, password, scaffold }
  const { isSending, outcome, send } = useOpenSession(() => signUp(request))

  const refusals = outcome?.kind === 'refused' ? [...mistakes, outcome.refusal] : mistakes
  const refusalAt = (place: RefusalPlace): Refusal | undefined =>
    refusals.find((refusal) => placeOf(refusal) === place)
  const errorAt = (place: RefusalPlace): string | undefined => {
    const refusal = refusalAt(place)
    return refusal && refusalLineOf(catalog, refusal)
  }

  const submit = (): void => {
    const found = mistakesOf(request)
    setMistakes(found)
    if (found.length === 0) {
      send()
    }
  }

  return (
    <AccountPanel
      title={catalog.authSignUpTitle()}
      lead={catalog.authTagline()}
      footer={
        <>
          {catalog.authSignUpSwitchPrompt()}
          <TextLink href="/sign-in">{catalog.authSignUpSwitchLink()}</TextLink>
        </>
      }
    >
      <AccountForm
        submitLine={catalog.authSignUpSubmit()}
        isSending={isSending}
        refusal={refusalAt('form')}
        onSubmit={submit}
      >
        <HelpLanguageChoice picked={scaffold} isDisabled={isSending} onPick={setPickedScaffold} />
        <EmailField value={email} onChange={setEmail} error={errorAt('email')} />
        <TextField
          label={lineLabelOf(catalog.authPassword(), language)}
          name="password"
          type="password"
          autoComplete="new-password"
          value={password}
          onChange={setPassword}
          hint={lineLabelOf(catalog.authSignUpPasswordHint(), language)}
          error={errorAt('password')}
        />
      </AccountForm>
    </AccountPanel>
  )
}
