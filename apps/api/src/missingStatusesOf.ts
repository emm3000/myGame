import { z } from 'zod'
import type { RecordedSitting } from './recordSittings'

export const DeclaredOperationsSchema = z.object({
  paths: z.record(
    z.string(),
    z.record(z.string(), z.object({ responses: z.record(z.string(), z.unknown()) })),
  ),
})

export type DeclaredOperations = z.infer<typeof DeclaredOperationsSchema>

type Operation = {
  readonly method: string
  readonly path: string
  readonly statuses: ReadonlyArray<string>
}

const operationsOf = ({ paths }: DeclaredOperations): ReadonlyArray<Operation> =>
  Object.entries(paths).flatMap(([path, methods]) =>
    Object.entries(methods).map(([method, { responses }]) => ({
      method: method.toUpperCase(),
      path,
      statuses: Object.keys(responses),
    })),
  )

const capitalized = (word: string): string => word.charAt(0).toUpperCase() + word.slice(1)

const routeOf = ({ method, path }: Operation): string =>
  [method.toLowerCase(), ...path.split(/[^A-Za-z0-9]+/).map((word) => capitalized(word))].join('')

const missingFrom = (
  { method, path, statuses }: Operation,
  sittings: ReadonlyArray<RecordedSitting>,
): ReadonlyArray<string> => {
  const sentPath = new RegExp(`^${path.replaceAll(/\{\w+\}/g, '[^/]+')}$`)
  const answered = new Set(
    sittings
      .flatMap(({ exchanges }) => exchanges)
      .filter(({ request }) => request.method === method && sentPath.test(request.path))
      .map(({ answer }) => String(answer.status)),
  )
  return statuses
    .filter((status) => !answered.has(status))
    .map((status) => `${method} ${path} ${status}`)
}

export const missingStatusesOf = (
  records: Readonly<Record<string, ReadonlyArray<RecordedSitting>>>,
  document: DeclaredOperations,
): ReadonlyArray<string> => {
  const operations = new Map(
    operationsOf(document).map((operation) => [routeOf(operation), operation]),
  )
  return Object.entries(records).flatMap(([route, sittings]) => {
    const operation = operations.get(route)
    if (operation === undefined) {
      throw new Error(`${route} names no operation of openapi.json`)
    }
    return missingFrom(operation, sittings)
  })
}
