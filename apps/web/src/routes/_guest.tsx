import { createFileRoute, Outlet, redirect } from '@tanstack/react-router'

export const Route = createFileRoute('/_guest')({
  ssr: false,
  beforeLoad: async ({ context }) => {
    const player = await context.apiClient.currentPlayer()
    if (player === 'unreachable') {
      return
    }
    if (player !== undefined) {
      throw redirect({ to: '/' })
    }
    await context.browserRecorder.deleteTakes()
  },
  component: Outlet,
})
