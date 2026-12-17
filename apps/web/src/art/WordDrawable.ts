export type PlaceSource = {
  readonly sourcePath: string
  readonly svg: string
}

export type WordDrawable = PlaceSource & {
  readonly path: string
  readonly contents: string
}
