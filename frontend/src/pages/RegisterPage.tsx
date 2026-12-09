import { useState, type FormEvent } from 'react'
import { useLocation, useNavigate } from 'react-router'
import { api } from '../api'
import AccountTabs from '../components/AccountTabs'
import { RULES } from '../passwordRules'

export default function RegisterPage() {
  const navigate = useNavigate()
  const from = (useLocation().state as { from?: string } | null)?.from
  const [username, setUsername] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (!RULES.every((rule) => rule.met(password))) {
      setError('Password must meet all three requirements.')
      return
    }
    try {
      await api('/api/auth/register', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, password, email }),
      })
      navigate('/login', { state: { message: 'Account created. Please sign in.', from } })
    } catch (problem) {
      setError((problem as Error).message)
    }
  }

  return (
    <main className="page">
      <h1>Create an account</h1>
      <AccountTabs />
      {error && <p className="banner" role="alert">{error}</p>}

      <form className="card" onSubmit={submit}>
        <div className="field">
          <label htmlFor="username">Username</label>
          <p className="hint">At least 3 characters.</p>
          <input id="username" type="text" minLength={3} required autoComplete="username"
            value={username} onChange={(event) => setUsername(event.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="email">Email</label>
          <p className="hint">Used if you forget your username or password.</p>
          <input id="email" type="email" required autoComplete="email"
            value={email} onChange={(event) => setEmail(event.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="password">Password</label>
          <input id="password" type={showPassword ? 'text' : 'password'} required autoComplete="new-password"
            value={password} onChange={(event) => setPassword(event.target.value)} />
          <label className="check">
            <input type="checkbox" checked={showPassword}
              onChange={(event) => setShowPassword(event.target.checked)} />
            Show password
          </label>
          {password && (
            <ul className="reqs" aria-live="polite">
              {RULES.map((rule) => {
                const met = rule.met(password)
                return (
                  <li key={rule.label} className={met ? 'met' : ''}>
                    <span aria-hidden="true">{met ? '✓' : '✗'}</span>
                    {rule.label}
                    <strong>{met ? 'Done' : 'Still needed'}</strong>
                  </li>
                )
              })}
            </ul>
          )}
        </div>
        <button className="primary" type="submit">Create account</button>
      </form>
    </main>
  )
}
