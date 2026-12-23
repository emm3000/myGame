import { useEffect, useRef, useState } from 'react'
import { type SendOutcome, verifyEmail } from '@/api/sendApi'

const invalidLink: SendOutcome = { kind: 'refused', refusal: { kind: 'TokenInvalid' } }

export function useVerifyEmail(token: string | undefined): SendOutcome | undefined {
  const [outcome, setOutcome] = useState(token === undefined ? invalidLink : undefined)
  const isPosted = useRef(false)

  useEffect(() => {
    if (token !== undefined && !isPosted.current) {
      isPosted.current = true
      void verifyEmail({ token }).then(setOutcome)
    }
  }, [token])

  return outcome
}
