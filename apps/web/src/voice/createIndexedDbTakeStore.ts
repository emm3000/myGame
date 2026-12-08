import type { KeepAnswer, TakeSlot, TakeStore } from './TakeStore'

const databaseName = 'myGame.takes'

const storeName = 'takes'

const deletionMarkKey = 0

const openDatabase = (): Promise<IDBDatabase> =>
  new Promise((resolve, reject) => {
    const opening = indexedDB.open(databaseName, 1)
    opening.onupgradeneeded = () => opening.result.createObjectStore(storeName)
    opening.onsuccess = () => resolve(opening.result)
    opening.onerror = () => reject(opening.error)
  })

const runOnTakes = async <T>(
  mode: IDBTransactionMode,
  startWork: (takes: IDBObjectStore) => () => T,
): Promise<T> => {
  const database = await openDatabase()
  return new Promise<T>((resolve, reject) => {
    const transaction = database.transaction(storeName, mode)
    const readAnswer = startWork(transaction.objectStore(storeName))
    transaction.oncomplete = () => resolve(readAnswer())
    transaction.onabort = () => reject(transaction.error)
  }).finally(() => database.close())
}

const nothing = (): undefined => undefined

const ensureDeletionMark = (): Promise<unknown> =>
  runOnTakes('readwrite', (takes) => {
    const freshMark = crypto.randomUUID()
    const held: IDBRequest<unknown> = takes.get(deletionMarkKey)
    held.onsuccess = () => {
      if (held.result === undefined) {
        takes.put(freshMark, deletionMarkKey)
      }
    }
    return () => held.result ?? freshMark
  })

const keepUnderMark = (mark: unknown, frame: string, take: Blob): Promise<KeepAnswer> =>
  runOnTakes<KeepAnswer>('readwrite', (takes) => {
    const held: IDBRequest<unknown> = takes.get(deletionMarkKey)
    held.onsuccess = () => {
      if (held.result === mark) {
        takes.put(take, frame)
      }
    }
    return () => (held.result === mark ? 'kept' : 'deleted')
  }).catch(() => 'unreachable')

const unreachableSlot: TakeSlot = { keep: async () => 'unreachable' }

export function createIndexedDbTakeStore(): TakeStore {
  return {
    read: async (frame) => {
      const kept = await runOnTakes<unknown>('readonly', (takes) => {
        const request: IDBRequest<unknown> = takes.get(frame)
        return () => request.result
      }).catch(nothing)
      return kept instanceof Blob ? kept : undefined
    },
    openSlot: (frame) =>
      ensureDeletionMark().then(
        (mark) => ({ keep: (take) => keepUnderMark(mark, frame, take) }),
        () => unreachableSlot,
      ),
    deleteAll: () =>
      runOnTakes('readwrite', (takes) => {
        takes.clear()
        return nothing
      }).catch(nothing),
  }
}
