import { createContext, useCallback, useContext, useRef, useState, type ReactNode } from 'react'
import { useNavigate } from 'react-router'
import { api, ApiError, type Analysis } from './api'
import { useAuth } from './auth'
import { splitDescription } from './description'
import { toUploadImage } from './image'
import { useSpeech } from './speech'

/**
 * Everything on the "Describe an image" screen. It lives above the pages, so the photo and its
 * description are still there after visiting another page to sign in.
 */
function useDescriberState() {
  const navigate = useNavigate()
  const { username, refresh } = useAuth()
  const { speaking, speak, stop } = useSpeech()
  const [photo, setPhoto] = useState<{ url: string; name: string } | null>(null)
  const [result, setResult] = useState<Analysis | null>(null)
  const [status, setStatus] = useState('No image chosen yet.')
  const [busy, setBusy] = useState(false)
  const [saving, setSaving] = useState(false)
  const [savedImages, setSavedImages] = useState<{ username: string; hashes: Set<string> } | null>(null)
  const [detailsShown, setDetailsShown] = useState(false)
  const [autoRead, setAutoRead] = useState(true)
  const autoReadRef = useRef(autoRead)
  autoReadRef.current = autoRead
  const requestId = useRef(0)
  const photoUrl = useRef<string | null>(null)
  const fileInput = useRef<HTMLInputElement>(null)

  const parts = result ? splitDescription(result.description) : null

  const load = useCallback(async (file: File) => {
    const id = ++requestId.current
    const current = () => id === requestId.current
    let upload: Blob
    try {
      upload = await toUploadImage(file)
    } catch {
      if (current()) setStatus(`Could not load image: ${file.name}`)
      return
    }
    if (!current()) return

    stop()
    if (photoUrl.current) URL.revokeObjectURL(photoUrl.current)
    photoUrl.current = URL.createObjectURL(file)
    setPhoto({ url: photoUrl.current, name: file.name })
    setResult(null)
    setDetailsShown(false)
    setBusy(true)
    setStatus('Analyzing the image locally.')

    let finished = false
    const poll = window.setInterval(async () => {
      try {
        const progress = await api<{ message: string }>('/api/analyze/progress')
        if (!finished && current() && progress.message) setStatus(progress.message)
      } catch {
        // The analysis request itself reports connection problems.
      }
    }, 1000)

    try {
      const form = new FormData()
      form.append('image', upload, 'image.png')
      form.append('fileName', file.name)
      const analysis = await api<Analysis>('/api/analyze', { method: 'POST', body: form })
      finished = true
      if (!current()) return
      setResult(analysis)
      setStatus(analysis.status)
      if (autoReadRef.current) speak(splitDescription(analysis.description).summary, setStatus)
    } catch (error) {
      finished = true
      if (current()) setStatus(`Image recognition failed: ${(error as Error).message}`)
    } finally {
      window.clearInterval(poll)
      if (current()) setBusy(false)
    }
  }, [speak, stop])

  const readAloud = () => {
    if (!result || !parts) return
    setStatus('Reading the description aloud...')
    speak(detailsShown ? result.description : parts.summary, setStatus)
  }

  const stopReading = () => {
    if (!speaking) return
    stop()
    setStatus('Stopped reading.')
  }

  const alreadySaved = Boolean(
    username && result && savedImages?.username === username && savedImages.hashes.has(result.imageHash),
  )

  const rememberSavedImage = (owner: string | null, imageHash: string) => {
    if (!owner) return
    setSavedImages((current) => {
      const hashes = current?.username === owner ? new Set(current.hashes) : new Set<string>()
      hashes.add(imageHash)
      return { username: owner, hashes }
    })
  }

  const save = async () => {
    if (!photo || !result || !parts || saving || alreadySaved) return
    setSaving(true)
    setStatus('Saving description to your history...')
    try {
      await api('/api/descriptions', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          fileName: photo.name,
          description: parts.summary,
          imageHash: result.imageHash,
        }),
      })
      rememberSavedImage(username, result.imageHash)
      setStatus('Description saved to your history.')
    } catch (error) {
      if (error instanceof ApiError && error.status === 401) {
        const message = 'Not signed in! Please sign in or create an account to save descriptions.'
        setStatus(message)
        await refresh()
        navigate('/login', { state: { message, from: '/' } })
      } else if (error instanceof ApiError && error.status === 409) {
        rememberSavedImage(username, result.imageHash)
        setStatus('This image is already in your history.')
      } else {
        setStatus(`Could not save the description: ${(error as Error).message}`)
      }
    } finally {
      setSaving(false)
    }
  }

  const choosePhoto = () => {
    navigate('/')
    fileInput.current?.click()
  }

  return {
    photo, result, parts, status, busy, saving, speaking, detailsShown, autoRead, fileInput,
    alreadySaved, canSave: parts !== null && !saving && !alreadySaved,
    load, readAloud, stopReading, save, choosePhoto, setAutoRead,
    toggleDetails: () => setDetailsShown((shown) => !shown),
  }
}

const DescriberContext = createContext<ReturnType<typeof useDescriberState> | null>(null)

export function DescriberProvider({ children }: { children: ReactNode }) {
  const describer = useDescriberState()
  return (
    <DescriberContext.Provider value={describer}>
      {children}
      <input
        ref={describer.fileInput}
        id="photo-input"
        type="file"
        accept="image/png,image/jpeg,image/gif,image/bmp,image/webp"
        hidden
        onChange={(event) => {
          const file = event.target.files?.[0]
          if (file) void describer.load(file)
          event.target.value = ''
        }}
      />
    </DescriberContext.Provider>
  )
}

export function useDescriber() {
  const describer = useContext(DescriberContext)
  if (!describer) throw new Error('useDescriber needs a DescriberProvider')
  return describer
}
