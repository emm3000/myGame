export const skeletonBlocks = (): ReadonlyArray<Element> => [
  ...document.querySelectorAll('[data-skeleton-block]'),
]

export const workingDots = (): ReadonlyArray<Element> => [
  ...document.querySelectorAll('[data-working-dot]'),
]
