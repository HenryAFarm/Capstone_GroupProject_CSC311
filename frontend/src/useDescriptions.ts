import { useCallback, useEffect, useState } from 'react'
import { api, ApiError, type SavedDescription } from './api'
import { useAuth } from './auth'

/** The signed-in user's saved descriptions; null while loading. */
export function useDescriptions() {
  const { refresh } = useAuth()
  const [descriptions, setDescriptions] = useState<SavedDescription[] | null>(null)
  const [error, setError] = useState('')

  const reload = useCallback(async () => {
    try {
      setDescriptions(await api<SavedDescription[]>('/api/descriptions'))
      setError('')
    } catch (problem) {
      // An expired session sends the page back to sign in.
      if (problem instanceof ApiError && problem.status === 401) await refresh()
      else setError((problem as Error).message)
    }
  }, [refresh])

  useEffect(() => {
    void reload()
  }, [reload])

  return { descriptions, error, reload }
}
