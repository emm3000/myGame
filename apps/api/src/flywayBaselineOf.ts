export const flywayBaselineOf = (dump: string): string =>
  dump
    .split('\n')
    .filter((line) => !/^\\(un)?restrict /.test(line))
    .join('\n')
