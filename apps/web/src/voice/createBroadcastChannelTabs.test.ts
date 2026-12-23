import { afterEach, expect, it, vi } from 'vitest'
import { createBroadcastChannelTabs } from './createBroadcastChannelTabs'

const opened: BroadcastChannel[] = []

class ClosedAfterTheTest extends BroadcastChannel {
  constructor(name: string) {
    super(name)
    opened.push(this)
  }
}

afterEach(() => {
  vi.unstubAllGlobals()
  for (const channel of opened.splice(0)) {
    channel.close()
  }
})

it('tells every other tab, never its own, that the takes were deleted', async () => {
  vi.stubGlobal('BroadcastChannel', ClosedAfterTheTest)
  const heard: string[] = []
  const tabs = ['telling', 'second', 'third'].map((name) => {
    const tab = createBroadcastChannelTabs()
    tab.onTakesDeleted(() => heard.push(name))
    return tab
  })

  tabs[0]?.tellTakesDeleted()

  await vi.waitFor(() => expect(heard.toSorted()).toEqual(['second', 'third']))
})

it('opens no channel on the server', () => {
  vi.stubGlobal('BroadcastChannel', ClosedAfterTheTest)
  vi.stubGlobal('window', undefined)

  createBroadcastChannelTabs().tellTakesDeleted()

  expect(opened).toEqual([])
})

it('leaves the page working in a browser that refuses the channel', () => {
  vi.stubGlobal(
    'BroadcastChannel',
    class {
      constructor() {
        throw new DOMException('refused', 'SecurityError')
      }
    },
  )

  expect(() => createBroadcastChannelTabs().tellTakesDeleted()).not.toThrow()
})
