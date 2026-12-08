export const markedLinesOf = (
  region: Element | null,
): ReadonlyArray<readonly [language: string | null, text: string | null]> =>
  [...(region?.querySelectorAll('[lang]') ?? [])].map((line) => [
    line.getAttribute('lang'),
    line.textContent,
  ])
