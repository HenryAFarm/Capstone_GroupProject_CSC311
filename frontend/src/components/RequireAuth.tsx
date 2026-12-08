import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router'
import { useAuth } from '../auth'

export default function RequireAuth({ purpose, children }: { purpose: string; children: ReactNode }) {
  const { username, ready, signedOut } = useAuth()
  const { pathname } = useLocation()

  if (!ready) return <main className="page"><p>Loading...</p></main>
  if (!username) {
    const state = signedOut
      ? { message: 'You have signed out.' }
      : { message: `Please sign in or create an account to ${purpose}.`, from: pathname }
    return <Navigate to="/login" replace state={state} />
  }
  return children
}
