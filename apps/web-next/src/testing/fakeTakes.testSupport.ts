import { vi } from 'vitest'

export interface FakeTakes {
  readonly kept: Set<string>
  readonly holdDeletion: () => () => void
}

const settled = <Answer>(answer: Promise<Answer>, onAnswer: () => void): void => {
  void answer.then(onAnswer)
}

export const keepTakes = (...frames: string[]): FakeTakes => {
  const kept = new Set(frames)
  let deletion = Promise.resolve()
  const deleteAll = (transaction: { oncomplete: () => void }): void =>
    settled(deletion, () => {
      kept.clear()
      transaction.oncomplete()
    })
  const database = {
    transaction: () => {
      const transaction = {
        oncomplete: (): void => undefined,
        objectStore: () => ({ clear: () => deleteAll(transaction) }),
      }
      return transaction
    },
    close: () => undefined,
  }
  vi.stubGlobal('indexedDB', {
    open: () => {
      const opening = { result: database, onsuccess: (): void => undefined }
      settled(Promise.resolve(), () => opening.onsuccess())
      return opening
    },
  })
  return {
    kept,
    holdDeletion: () => {
      let finish = (): void => undefined
      deletion = new Promise((resolve) => {
        finish = resolve
      })
      return () => finish()
    },
  }
}
