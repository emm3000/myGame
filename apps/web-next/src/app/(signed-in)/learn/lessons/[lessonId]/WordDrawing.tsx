import type { ReactElement } from 'react'

const outlineByWord = new Map(
  Object.entries({
    home: (
      <>
        <polygon points="8,140 8,94 28,74 48,94 48,140" />
        <polygon points="44,140 44,104 68,84 92,104 92,140" />
      </>
    ),
    farm: (
      <>
        <polygon points="10,140 10,96 22,76 44,64 66,76 78,96 78,140" />
        <rect x="80" y="70" width="18" height="70" />
        <circle cx="89" cy="70" r="9" />
      </>
    ),
    factory: (
      <polygon points="4,140 4,100 26,84 26,100 48,84 48,100 70,84 70,100 72,100 72,48 86,48 86,140" />
    ),
    station: (
      <>
        <rect x="6" y="92" width="52" height="48" />
        <polygon points="72,140 80,60 84,60 92,140" />
        <rect x="68" y="64" width="28" height="3" />
        <rect x="72" y="78" width="20" height="3" />
      </>
    ),
    storage: <polygon points="2,140 2,100 50,84 98,100 98,140" />,
    school: (
      <>
        <rect x="6" y="90" width="88" height="50" />
        <polygon points="2,90 50,66 98,90" />
        <rect x="44" y="54" width="12" height="20" />
        <polygon points="42,54 50,44 58,54" />
      </>
    ),
    office: (
      <>
        <rect x="22" y="24" width="56" height="116" />
        <rect x="49" y="10" width="2" height="14" />
      </>
    ),
  }),
)

export function WordDrawing({ word }: { readonly word: string }): ReactElement | undefined {
  const outline = outlineByWord.get(word)
  if (outline === undefined) {
    return undefined
  }
  return (
    <svg
      viewBox="0 0 100 142"
      fill="currentColor"
      aria-hidden="true"
      className="size-place-card shrink-0 self-center"
    >
      {outline}
    </svg>
  )
}
