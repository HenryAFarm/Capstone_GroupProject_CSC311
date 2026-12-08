import { NavLink, useLocation } from 'react-router'

export default function AccountTabs() {
  // Carries "where you were going" between the two tabs.
  const { state } = useLocation()
  const from = (state as { from?: string } | null)?.from

  return (
    <nav className="tabs" aria-label="Choose what to do">
      <NavLink className="btn" to="/login" state={{ from }}>Sign in</NavLink>
      <NavLink className="btn" to="/register" state={{ from }}>Create account</NavLink>
    </nav>
  )
}
