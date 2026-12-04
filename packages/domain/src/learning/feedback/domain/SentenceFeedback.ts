export type SentenceFeedback =
  | { readonly kind: 'natural' }
  | { readonly kind: 'corrected'; readonly correction: string }
  | { readonly kind: 'unclear' }
