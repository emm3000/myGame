import { render } from '@testing-library/react'
import { expect, it } from 'vitest'
import { PlaceArt } from './PlaceArt'
import { placeSilhouetteOf } from './placeSilhouetteOf'

it('stays out of the accessibility tree, since the word is written beside it', () => {
  const { container } = render(<PlaceArt shapes={placeSilhouetteOf('homes', 'on-block')} />)

  expect(container.querySelector('svg')?.getAttribute('aria-hidden')).toBe('true')
})
