export interface Sounding {
  readonly isSounding: () => boolean
  readonly onChanged: (listener: () => void) => () => void
}
