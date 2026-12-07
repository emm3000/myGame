import { createLink, type LinkComponent } from '@tanstack/react-router'
import type { ComponentProps, ReactElement } from 'react'

const wholeCardClass = 'after:absolute after:inset-0 after:rounded-lg'

const cardFocusClass =
  'outline-none focus-visible:after:outline-3 focus-visible:after:outline-offset-2 focus-visible:after:outline-focus'

function CardAnchor(props: Omit<ComponentProps<'a'>, 'className'>): ReactElement {
  return <a {...props} className={`text-ink no-underline ${wholeCardClass} ${cardFocusClass}`} />
}

export const CardDoor: LinkComponent<typeof CardAnchor> = createLink(CardAnchor)
