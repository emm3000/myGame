import type { Microphone, MicrophoneAnswer, OpenMicrophone } from './Microphone'

const release = (stream: MediaStream): void => {
  for (const track of stream.getTracks()) {
    track.stop()
  }
}

const startRecording = (stream: MediaStream): OpenMicrophone => {
  const recorder = new MediaRecorder(stream)
  const heard: Blob[] = []
  recorder.addEventListener('dataavailable', ({ data }) => heard.push(data))
  const recorded = new Promise<Blob>((resolve) => {
    recorder.addEventListener('stop', () => resolve(new Blob(heard, { type: recorder.mimeType })))
  })
  recorder.start()
  return {
    finish: () => {
      if (recorder.state !== 'inactive') {
        recorder.stop()
      }
      release(stream)
      return recorded
    },
  }
}

const openStream = (stream: MediaStream): MicrophoneAnswer => {
  try {
    return { kind: 'open', microphone: startRecording(stream) }
  } catch {
    release(stream)
    return { kind: 'unreachable' }
  }
}

const refusalOf = (error: unknown): MicrophoneAnswer => ({
  kind:
    error instanceof DOMException && error.name === 'NotAllowedError' ? 'denied' : 'unreachable',
})

export function createUserMediaMicrophone(): Microphone {
  return {
    open: async () => {
      const devices: MediaDevices | undefined = navigator.mediaDevices
      return devices === undefined
        ? { kind: 'unreachable' }
        : devices.getUserMedia({ audio: true }).then(openStream, refusalOf)
    },
  }
}
