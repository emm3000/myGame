import { createLink, type LinkComponent } from '@tanstack/react-router'
import type { ComponentProps, ReactElement } from 'react'
import { focusTargetClass } from './focusTargetClass'

function TextAnchor(props: Omit<ComponentProps<'a'>, 'className'>): ReactElement {
  return (
    <a
      {...props}
      className={`inline-flex min-h-control items-center rounded-sm font-sans text-ink text-label underline underline-offset-2 ${focusTargetClass}`}
    />
  )
}

export const TextLink: LinkComponent<typeof TextAnchor> = createLink(TextAnchor)
