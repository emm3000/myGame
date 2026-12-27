import { act } from '@testing-library/react'

export interface HeldAnswer {
  readonly answer: () => Promise<Response>
  readonly arrive: () => Promise<void>
}

export const holdAnswer = (body: unknown): HeldAnswer => {
  let release = (): void => undefined
  const held = new Promise<Response>((resolve) => {
    release = () => resolve(Response.json(body))
  })
  return { answer: () => held, arrive: () => act(async () => release()) }
}
