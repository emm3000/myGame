export const lessonNumberOf = (
  lessonId: string,
  { lessons }: { readonly lessons: ReadonlyArray<{ readonly id: string }> },
): number => lessons.findIndex(({ id }) => id === lessonId) + 1
