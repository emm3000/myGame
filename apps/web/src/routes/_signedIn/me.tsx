import { createFileRoute } from '@tanstack/react-router'
import type { ReactElement } from 'react'
import { SignOutColumn } from '../../auth/SignOutColumn'
import { useLayoutPlayer } from '../../auth/useLayoutPlayer'
import { useLayoutLearner } from '../../learner/useLayoutLearner'
import { SettingsScreen } from '../../settings/SettingsScreen'
import { useScaffoldSetting } from '../../settings/useScaffoldSetting'
import { useThemePick } from '../../settings/useThemePick'

function MeRoute(): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const player = useLayoutPlayer()
  const learner = useLayoutLearner()
  const setting = useScaffoldSetting(apiClient, player.scaffold, learner.reread)
  const theme = useThemePick()
  return (
    <SignOutColumn apiClient={apiClient}>
      <SettingsScreen
        stored={setting.stored}
        change={setting.change}
        onPick={setting.pick}
        theme={theme}
      />
    </SignOutColumn>
  )
}

export const Route = createFileRoute('/_signedIn/me')({
  component: MeRoute,
})
