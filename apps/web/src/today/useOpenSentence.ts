import { type RefObject, useEffect, useRef, useState } from 'react'

export interface OpenSentence {
  readonly text: string | null
  readonly ref: RefObject<HTMLDivElement | null>
  readonly toggle: (text: string) => void
}

export function useOpenSentence(listedTexts: ReadonlyArray<string>): OpenSentence {
  const ref = useRef<HTMLDivElement>(null)
  const [text, setText] = useState<string | null>(null)
  if (text !== null && !listedTexts.includes(text)) {
    setText(null)
  }
  useEffect(() => {
    if (text !== null) {
      ref.current?.scrollIntoView({ block: 'nearest' })
    }
  }, [text])
  return {
    text,
    ref,
    toggle: (tapped) => setText((open) => (open === tapped ? null : tapped)),
  }
}
