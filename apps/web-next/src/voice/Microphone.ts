export interface OpenMicrophone {
  readonly finish: () => Promise<Blob>
}

export type MicrophoneAnswer =
  | { readonly kind: 'open'; readonly microphone: OpenMicrophone }
  | { readonly kind: 'denied' }
  | { readonly kind: 'unreachable' }

export interface Microphone {
  readonly open: () => Promise<MicrophoneAnswer>
}
