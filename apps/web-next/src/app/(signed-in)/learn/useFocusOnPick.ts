import { type RefObject, useEffect, useRef } from 'react'

export function useFocusOnPick(pickedId: string | null): RefObject<HTMLHeadingElement | null> {
  const title = useRef<HTMLHeadingElement>(null)
  const pickedBefore = useRef(pickedId)

  useEffect(() => {
    if (pickedId !== pickedBefore.current) {
      pickedBefore.current = pickedId
      title.current?.focus()
    }
  }, [pickedId])

  return title
}
