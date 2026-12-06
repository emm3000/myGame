import { createLink, type LinkComponent } from '@tanstack/react-router'
import type { ComponentProps, ReactElement } from 'react'
import { type ActionTone, buttonClassOf } from './buttonClassOf'
import { ForwardIcon } from './icons/ForwardIcon'

export type LinkTone = Extract<ActionTone, 'go' | 'outlined'> | 'door'

type ButtonAnchorProps = Omit<ComponentProps<'a'>, 'className'> & { readonly tone: LinkTone }

function ButtonAnchor({ tone, children, ...props }: ButtonAnchorProps): ReactElement {
  const isDoor = tone === 'door'
  return (
    <a
      {...props}
      data-tone={tone}
      className={`no-underline ${buttonClassOf(isDoor ? 'outlined' : tone, 'can')}`}
    >
      {children}
      {isDoor && <ForwardIcon sizeClass="size-icon-small" />}
    </a>
  )
}

export const ButtonLink: LinkComponent<typeof ButtonAnchor> = createLink(ButtonAnchor)
