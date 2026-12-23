'use client'
import { useLayoutEffect } from 'react'
import { showKeptTheme } from './pickedTheme'

export function HoldPickedTheme(): null {
  useLayoutEffect(showKeptTheme, [])

  return null
}
