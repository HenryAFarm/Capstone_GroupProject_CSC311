import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api } from './api'

interface Auth {
  /** null when signed out */
  username: string | null
  /** false until the server has said whether there is a session */
  ready: boolean
  /** true from choosing Sign out until the sign-in page has appeared, so it can say so */
  signedOut: boolean
  acknowledgeSignOut: () => void
  signIn: (username: string, password: string) => Promise<void>
  signOut: () => Promise<void>
  refresh: () => Promise<void>
}

const AuthContext = createContext<Auth | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [username, setUsername] = useState<string | null>(null)
  const [ready, setReady] = useState(false)
  const [signedOut, setSignedOut] = useState(false)

  const refresh = useCallback(async () => {
    try {
      const account = await api<{ username: string }>('/api/account/me')
      setUsername(account.username)
    } catch {
      setUsername(null)
    } finally {
      setReady(true)
    }
  }, [])

  const signIn = useCallback(async (name: string, password: string) => {
    await api('/api/auth/login', { method: 'POST', body: new URLSearchParams({ username: name, password }) })
    setSignedOut(false)
    await refresh()
  }, [refresh])

  const signOut = useCallback(async () => {
    await api('/api/auth/logout', { method: 'POST' })
    setSignedOut(true)
    setUsername(null)
  }, [])

  const acknowledgeSignOut = useCallback(() => setSignedOut(false), [])

  useEffect(() => {
    void refresh()
  }, [refresh])

  const value = useMemo(
    () => ({ username, ready, signedOut, acknowledgeSignOut, signIn, signOut, refresh }),
    [username, ready, signedOut, acknowledgeSignOut, signIn, signOut, refresh],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('useAuth needs an AuthProvider')
  return auth
}
