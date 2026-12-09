import { type RefObject, useEffect, useRef, useState } from 'react'

interface Opening {
  readonly text: string
  readonly isPlayOffered: boolean
}

export interface OpenSentence {
  readonly text: string | null
  readonly ref: RefObject<HTMLDivElement | null>
  readonly toggle: (text: string) => void
  readonly offerPlay: (text: string, isPlayOffered: boolean) => void
}

export function useOpenSentence(
  listedTexts: ReadonlyArray<string>,
  isMicrophoneDenied: boolean,
): OpenSentence {
  const ref = useRef<HTMLDivElement>(null)
  const [opening, setOpening] = useState<Opening | null>(null)
  if (opening !== null && !listedTexts.includes(opening.text)) {
    setOpening(null)
  }
  const text = opening?.text ?? null
  const isPlayOffered = opening?.isPlayOffered === true
  useEffect(() => {
    if (text !== null) {
      ref.current?.scrollIntoView({ block: 'nearest' })
    }
  }, [text])
  useEffect(() => {
    if (isPlayOffered) {
      ref.current?.scrollIntoView({ block: 'nearest' })
    }
  }, [isPlayOffered])
  useEffect(() => {
    if (isMicrophoneDenied) {
      ref.current?.scrollIntoView({ block: 'nearest' })
    }
  }, [isMicrophoneDenied])
  return {
    text,
    ref,
    toggle: (tapped) =>
      setOpening((open) => (open?.text === tapped ? null : { text: tapped, isPlayOffered: false })),
    offerPlay: (offered, isOffered) =>
      setOpening((open) =>
        open?.text === offered ? { text: offered, isPlayOffered: isOffered } : open,
      ),
  }
}
