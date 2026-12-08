import { type RefObject, useLayoutEffect, useRef } from 'react'

export function useFocusHandover<Element extends HTMLElement>(
  focusNext: () => void,
): RefObject<Element | null> {
  const ref = useRef<Element>(null)
  useLayoutEffect(() => {
    const leaving = ref.current
    return () => {
      if (leaving?.contains(document.activeElement)) {
        focusNext()
      }
    }
  }, [focusNext])
  return ref
}
