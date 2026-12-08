import { useCallback, useRef, useState } from 'react'
import { sentences } from './description'

/** Reading aloud with the browser's own voice (replaces the PowerShell speech process). */
export function useSpeech() {
  const [speaking, setSpeaking] = useState(false)
  const run = useRef(0)
  // Holding on to the utterances stops some browsers discarding them before "onend" fires.
  const queued = useRef<SpeechSynthesisUtterance[]>([])

  const stop = useCallback(() => {
    run.current++
    window.speechSynthesis?.cancel()
    setSpeaking(false)
  }, [])

  const speak = useCallback((text: string, onFinished: (message: string) => void) => {
    if (!window.speechSynthesis) {
      onFinished('This browser cannot read aloud.')
      return
    }
    const mine = ++run.current
    window.speechSynthesis.cancel()
    // One sentence at a time: long single utterances get cut off in some browsers.
    queued.current = sentences(text).map((part) => new SpeechSynthesisUtterance(part))
    queued.current.forEach((utterance, index) => {
      utterance.onend = () => {
        if (mine === run.current && index === queued.current.length - 1) {
          setSpeaking(false)
          onFinished('Finished reading the description aloud.')
        }
      }
      utterance.onerror = (event) => {
        if (mine !== run.current) return
        stop()
        onFinished(event.error === 'not-allowed'
          ? 'The browser blocked automatic reading. Choose "Read aloud" to hear it.'
          : `Text-to-speech failed: ${event.error}`)
      }
      window.speechSynthesis.speak(utterance)
    })
    setSpeaking(true)
  }, [stop])

  return { speaking, speak, stop }
}
