import type { Route } from 'next'

export type Address = Route<`/learn/lessons/${string}` | `/learn/texts/${string}`>
