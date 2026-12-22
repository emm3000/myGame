import type { ReactElement } from 'react'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { lineLabelOf } from '@/design-system/lineLabelOf'
import { TextField } from '@/design-system/TextField'

export interface EmailFieldProps {
  readonly value: string
  readonly onChange: (email: string) => void
  readonly error?: string | undefined
}

export function EmailField({ value, onChange, error }: EmailFieldProps): ReactElement {
  const { catalog, language } = useSignedOutCopy()
  return (
    <TextField
      label={lineLabelOf(catalog.authEmail(), language)}
      name="email"
      type="email"
      autoComplete="email"
      value={value}
      onChange={onChange}
      error={error}
    />
  )
}
