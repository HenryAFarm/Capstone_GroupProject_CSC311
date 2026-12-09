import { useEffect, useState, type FormEvent } from 'react'
import { api } from '../api'
import AccountTabs from '../components/AccountTabs'

export default function ForgotUsernamePage() {
  const [email, setEmail] = useState('')
  const [emailed, setEmailed] = useState(false)   // true when the server can send email
  const [sent, setSent] = useState(false)
  const [found, setFound] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    api<{ emailed: boolean }>('/api/auth/recovery').then((mode) => setEmailed(mode.emailed), () => undefined)
  }, [])

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setError('')
    setFound('')
    setSent(false)
    try {
      const result = await api<{ emailed: boolean; username?: string }>('/api/auth/forgot-username', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email }),
      })
      if (result.username) setFound(result.username)
      else setSent(true)
    } catch (problem) {
      setError((problem as Error).message)
    }
  }

  return (
    <main className="page">
      <h1>Forgot username</h1>
      <AccountTabs />
      {error && <p className="banner" role="alert">{error}</p>}
      {sent && <p className="banner" role="status">If an account uses that email, we just sent it the username.</p>}
      {found && <p className="banner" role="status">Your username is <strong>{found}</strong>.</p>}

      <form className="card" onSubmit={submit}>
        <div className="field">
          <label htmlFor="email">Email used to sign up</label>
          <input id="email" type="email" required autoComplete="email"
            value={email} onChange={(event) => setEmail(event.target.value)} />
        </div>
        <button className="primary" type="submit">{emailed ? 'Email me my username' : 'Find my username'}</button>
      </form>
    </main>
  )
}
