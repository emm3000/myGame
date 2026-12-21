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

const isParameter = (segment: string): boolean => /^\{[^{}]+\}$/.test(segment)

const isRequestTo = (path: string, requestPath: string): boolean => {
  const asked = new URL(requestPath, 'http://localhost').pathname.split('/')
  const declared = path.split('/')
  return (
    declared.length === asked.length &&
    declared.every((segment, index) =>
      isParameter(segment) ? asked[index] !== '' : segment === asked[index],
    )
  )
}

const answeredBy = (
  { method, path }: Omit<Operation, 'statuses'>,
  sittings: ReadonlyArray<RecordedSitting>,
): ReadonlySet<string> =>
  new Set(
    sittings
      .flatMap(({ exchanges }) => exchanges)
      .filter(({ request }) => request.method === method && isRequestTo(path, request.path))
      .map(({ answer }) => `${method} ${path} ${answer.status}`),
  )

const hint = { method: 'POST', path: '/reviews/{wordId}/hint' }
const unreachable = `${hint.method} ${hint.path} 400`

const missingFrom = (
  operation: Operation,
  sittings: ReadonlyArray<RecordedSitting>,
): ReadonlyArray<string> => {
  const answered = answeredBy(operation, sittings)
  return operation.statuses
    .map((status) => `${operation.method} ${operation.path} ${status}`)
    .filter((name) => name !== unreachable && !answered.has(name))
}

export const missingStatusesOf = (
  records: Readonly<Record<string, ReadonlyArray<RecordedSitting>>>,
  document: DeclaredOperations,
): ReadonlyArray<string> => {
  if (answeredBy(hint, Object.values(records).flat()).has(unreachable)) {
    throw new Error(`the record holds ${unreachable}, which the check names as unreachable`)
  }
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
