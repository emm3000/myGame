import type { TakeStore } from './TakeStore'

const databaseName = 'myGame.takes'

const storeName = 'takes'

const openDatabase = (): Promise<IDBDatabase> =>
  new Promise((resolve, reject) => {
    const opening = indexedDB.open(databaseName, 1)
    opening.onupgradeneeded = () => opening.result.createObjectStore(storeName)
    opening.onsuccess = () => resolve(opening.result)
    opening.onerror = () => reject(opening.error)
  })

const runOnTakes = async <T>(
  mode: IDBTransactionMode,
  requestOf: (takes: IDBObjectStore) => IDBRequest<T>,
): Promise<T> => {
  const database = await openDatabase()
  return new Promise<T>((resolve, reject) => {
    const transaction = database.transaction(storeName, mode)
    const request = requestOf(transaction.objectStore(storeName))
    transaction.oncomplete = () => resolve(request.result)
    transaction.onabort = () => reject(transaction.error)
  }).finally(() => database.close())
}

const nothing = (): undefined => undefined

export function createIndexedDbTakeStore(): TakeStore {
  return {
    read: async (frame) => {
      const kept: unknown = await runOnTakes<unknown>('readonly', (takes) =>
        takes.get(frame),
      ).catch(nothing)
      return kept instanceof Blob ? kept : undefined
    },
    keep: (frame, take) =>
      runOnTakes('readwrite', (takes) => takes.put(take, frame)).then(nothing, nothing),
    deleteAll: () => runOnTakes('readwrite', (takes) => takes.clear()).then(nothing, nothing),
  }
}
