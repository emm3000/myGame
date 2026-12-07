export const throughStorage = <T>(
  storageOf: () => Storage,
  use: (storage: Storage) => T,
): T | undefined => {
  try {
    return use(storageOf())
  } catch {
    return undefined
  }
}
