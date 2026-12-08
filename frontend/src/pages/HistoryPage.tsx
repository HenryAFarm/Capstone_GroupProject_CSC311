import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { api, type SavedDescription } from '../api'
import { useAuth } from '../auth'
import { formatSaved } from '../report'
import { useDescriptions } from '../useDescriptions'

export default function HistoryPage() {
  const { username } = useAuth()
  const { descriptions, error, reload } = useDescriptions()
  const [deleteError, setDeleteError] = useState('')

  useEffect(() => setDeleteError(''), [descriptions])

  const remove = async (item: SavedDescription) => {
    try {
      await api(`/api/descriptions/${item.id}`, { method: 'DELETE' })
      await reload()
    } catch (problem) {
      setDeleteError((problem as Error).message)
    }
  }

  return (
    <main className="page wide">
      <h1>My saved descriptions</h1>
      <p className="muted">Signed in as <strong>{username}</strong>. Newest first.</p>
      {(error || deleteError) && <p className="banner" role="alert">{error || deleteError}</p>}
      {descriptions?.length === 0 && (
        <p className="banner">
          No saved descriptions yet. Describe a photo and choose "Save to my history".
        </p>
      )}

      <ol className="list">
        {descriptions?.map((item) => (
          <li className="item" key={item.id}>
            <h2>{item.fileName}</h2>
            <p className="muted">Saved {formatSaved(item.createdAt)}</p>
            <p>{item.description}</p>
            <button type="button" aria-label={`Delete description of ${item.fileName}`}
              onClick={() => void remove(item)}>
              Delete
            </button>
          </li>
        ))}
      </ol>

      <p><Link className="btn" to="/profile">Back to my account</Link></p>
    </main>
  )
}
