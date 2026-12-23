import type { OtherTabs } from './OtherTabs'

const openChannel = (): BroadcastChannel | undefined => {
  if (typeof window === 'undefined') {
    return undefined
  }
  try {
    return new BroadcastChannel('myGame.takesDeleted')
  } catch {
    return undefined
  }
}

export function createBroadcastChannelTabs(): OtherTabs {
  const channel = openChannel()
  return {
    tellTakesDeleted: () => channel?.postMessage(null),
    onTakesDeleted: (listener) => channel?.addEventListener('message', listener),
  }
}
