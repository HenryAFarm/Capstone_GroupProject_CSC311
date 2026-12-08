import { Link } from 'react-router'
import { useAuth } from '../auth'

export default function ProfilePage() {
  const { username, signOut } = useAuth()

  return (
    <main className="page">
      <h1>My account</h1>
      <p>Signed in as <strong>{username}</strong>.</p>
      <div className="actions">
        <Link className="btn" to="/history">My saved descriptions</Link>
        <Link className="btn" to="/report">Generate report</Link>
        <button type="button" onClick={() => void signOut()}>Sign out</button>
      </div>
    </main>
  )
}
