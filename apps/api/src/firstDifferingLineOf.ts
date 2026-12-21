export const firstDifferingLineOf = (migrated: string, baseline: string): string => {
  const migratedLines = migrated.split('\n')
  const baselineLines = baseline.split('\n')
  const differing = migratedLines.findIndex((line, index) => line !== baselineLines[index])
  const index = differing === -1 ? migratedLines.length : differing
  return [
    `line ${index + 1}`,
    `Drizzle's: ${migratedLines[index] ?? 'nothing'}`,
    `V1's: ${baselineLines[index] ?? 'nothing'}`,
  ].join('\n')
}
