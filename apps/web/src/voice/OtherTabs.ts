export interface OtherTabs {
  readonly tellTakesDeleted: () => void
  readonly onTakesDeleted: (listener: () => void) => void
}
