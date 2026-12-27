import { es } from '@mygame/catalog'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { type Tab, tabFaces } from '@/shell/tabs'

export const openTab = (tab: Tab): Promise<void> => {
  const bar = screen.getByRole('navigation')
  const link = within(bar).getByRole('link', { name: new RegExp(`^${tabFaces[tab].nameOf(es)}`) })
  return act(async () => void fireEvent.click(link))
}
