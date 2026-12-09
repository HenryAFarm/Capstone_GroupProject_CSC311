import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { api } from '../api'
import NewPasswordField from '../components/NewPasswordField'

/** Where the emailed reset link lands: /reset-password?token=... */
export default function ResetPasswordPage() {
  const navigate = useNavigate()
  const token = useSearchParams()[0].get('token') ?? ''
  const [valid, setValid] = useState<boolean | null>(null)   // null until the server has answered
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    api('/api/auth/reset-password?token=' + encodeURIComponent(token)).then(() => setValid(true), () => setValid(false))
  }, [token])

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setError('')
    try {
      await api('/api/auth/reset-password', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ token, password }),
      })
      navigate('/login', { state: { message: 'Password changed. Please sign in.' } })
    } catch (problem) {
      setError((problem as Error).message)
    }
  }

  return (
    <main className="page">
      <h1>Choose a new password</h1>
      {error && <p className="banner" role="alert">{error}</p>}
      {valid === false && (
        <p className="banner" role="alert">
          This reset link is invalid, already used, or has expired. <Link to="/forgot-password">Ask for a new one</Link>.
        </p>
      )}
      {valid && (
        <form className="card" onSubmit={submit}>
          <NewPasswordField id="password" label="New password" value={password} onChange={setPassword} />
          <button className="primary" type="submit">Save new password</button>
        </form>
      )}
    </main>
  )
}
