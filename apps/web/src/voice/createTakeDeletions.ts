export interface TakeDeletions {
  readonly watch: () => () => boolean
  readonly countDeletion: () => void
  readonly tellListeners: () => void
  readonly onDeleted: (listener: () => void) => () => void
}

export function createTakeDeletions(): TakeDeletions {
  const listeners = new Set<() => void>()
  let deletions = 0
  return {
    watch: () => {
      const deletionsBefore = deletions
      return () => deletions !== deletionsBefore
    },
    countDeletion: () => {
      deletions += 1
    },
    tellListeners: () => {
      for (const listener of listeners) {
        listener()
      }
    },
    onDeleted: (listener) => {
      listeners.add(listener)
      return () => listeners.delete(listener)
    },
  }
}
