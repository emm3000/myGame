export type CommonTokens = {
  readonly frameIndexes: ReadonlySet<number>
  readonly typedIndexes: ReadonlySet<number>
}

type CommonLengths = ReadonlyArray<ReadonlyArray<number>>

const lengthAt = (lengths: CommonLengths, frameCount: number, typedCount: number): number =>
  lengths[frameCount]?.[typedCount] ?? 0

const commonLengthsOf = (
  frame: ReadonlyArray<string>,
  typed: ReadonlyArray<string>,
): CommonLengths => {
  const lengths: Array<ReadonlyArray<number>> = [[]]
  for (const [frameIndex, frameToken] of frame.entries()) {
    const row = [0]
    for (const [typedIndex, typedToken] of typed.entries()) {
      row.push(
        frameToken === typedToken
          ? lengthAt(lengths, frameIndex, typedIndex) + 1
          : Math.max(lengthAt(lengths, frameIndex, typedIndex + 1), row[typedIndex] ?? 0),
      )
    }
    lengths.push(row)
  }
  return lengths
}

export const commonTokensOf = (
  frame: ReadonlyArray<string>,
  typed: ReadonlyArray<string>,
): CommonTokens => {
  const lengths = commonLengthsOf(frame, typed)
  const frameIndexes = new Set<number>()
  const typedIndexes = new Set<number>()
  let frameCount = frame.length
  let typedCount = typed.length
  while (frameCount > 0 && typedCount > 0) {
    if (frame[frameCount - 1] === typed[typedCount - 1]) {
      frameCount -= 1
      typedCount -= 1
      frameIndexes.add(frameCount)
      typedIndexes.add(typedCount)
    } else if (
      lengthAt(lengths, frameCount - 1, typedCount) > lengthAt(lengths, frameCount, typedCount - 1)
    ) {
      frameCount -= 1
    } else {
      typedCount -= 1
    }
  }
  return { frameIndexes, typedIndexes }
}
