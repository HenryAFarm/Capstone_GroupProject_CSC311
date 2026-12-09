import { useEffect, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router'
import { api } from '../api'
import AccountTabs from '../components/AccountTabs'
import NewPasswordField from '../components/NewPasswordField'

export default function ForgotPasswordPage() {
  const navigate = useNavigate()
  const [username, setUsername] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [emailed, setEmailed] = useState(false)   // true when the server can send email
  const [sent, setSent] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    api<{ emailed: boolean }>('/api/auth/recovery').then((mode) => setEmailed(mode.emailed), () => undefined)
  }, [])

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setError('')
    try {
      const result = await api<{ emailed: boolean }>('/api/auth/forgot-password', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, email, password }),
      })
      if (result.emailed) setSent(true)
      else navigate('/login', { state: { message: 'Password changed. Please sign in.' } })
    } catch (problem) {
      setError((problem as Error).message)
    }
  }

  return (
    <main className="page">
      <h1>Forgot password</h1>
      <AccountTabs />
      {error && <p className="banner" role="alert">{error}</p>}
      {sent && (
        <p className="banner" role="status">
          If an account uses that email, we just sent it a link to choose a new password. The link works for 30 minutes.
        </p>
      )}

      <form className="card" onSubmit={submit}>
        {!emailed && (
          <div className="field">
            <label htmlFor="username">Username</label>
            <input id="username" type="text" required autoComplete="username"
              value={username} onChange={(event) => setUsername(event.target.value)} />
          </div>
        )}
        <div className="field">
          <label htmlFor="email">Email used to sign up</label>
          <input id="email" type="email" required autoComplete="email"
            value={email} onChange={(event) => setEmail(event.target.value)} />
        </div>
        {!emailed && <NewPasswordField id="password" label="New password" value={password} onChange={setPassword} />}
        <button className="primary" type="submit">{emailed ? 'Email me a reset link' : 'Reset password'}</button>
      </form>
    </main>
  )
}
