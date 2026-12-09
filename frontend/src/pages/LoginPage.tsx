import { useEffect, useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { ApiError } from '../api'
import { useAuth } from '../auth'
import AccountTabs from '../components/AccountTabs'

export default function LoginPage() {
  const { signIn, acknowledgeSignOut } = useAuth()
  const navigate = useNavigate()
  const state = useLocation().state as { message?: string; from?: string } | null
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => acknowledgeSignOut(), [acknowledgeSignOut])

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setError('')
    try {
      await signIn(username, password)
      navigate(state?.from ?? '/')
    } catch (problem) {
      setError(problem instanceof ApiError && problem.status === 401
        ? 'Wrong username or password. Check them and try again.'
        : (problem as Error).message)
    }
  }

  return (
    <main className="page">
      <h1>Sign in</h1>
      <AccountTabs />
      {state?.message && !error && <p className="banner" role="status">{state.message}</p>}
      {error && <p className="banner" role="alert">{error}</p>}

      <form className="card" onSubmit={submit}>
        <div className="field">
          <label htmlFor="username">Username</label>
          <input id="username" type="text" required autoComplete="username"
            value={username} onChange={(event) => setUsername(event.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="password">Password</label>
          <input id="password" type={showPassword ? 'text' : 'password'} required autoComplete="current-password"
            value={password} onChange={(event) => setPassword(event.target.value)} />
          <label className="check">
            <input type="checkbox" checked={showPassword}
              onChange={(event) => setShowPassword(event.target.checked)} />
            Show password
          </label>
        </div>
        <button className="primary" type="submit">Sign in</button>
        <p className="hint">
          <Link to="/forgot-username">Forgot username?</Link> · <Link to="/forgot-password">Forgot password?</Link>
        </p>
      </form>
    </main>
  )
}
