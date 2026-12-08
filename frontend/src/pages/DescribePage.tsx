import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { useAuth } from '../auth'
import { useDescriber } from '../describer'

export default function DescribePage() {
  const { username } = useAuth()
  const describer = useDescriber()
  const dragging = useDropAnywhere(describer.load)
  const { photo, result, parts, busy, speaking, detailsShown } = describer

  return (
    <main className="page wide">
      <h1>Describe an image</h1>

      <section className="card">
        <h2><span className="step">1</span> Choose a photo</h2>
        <div className="chooser">
          <div>
            <button type="button" className="primary big" onClick={describer.choosePhoto}>Choose a photo</button>
            <p className="muted">Shortcut: Ctrl + O. You can also drag a photo into this window.</p>
          </div>
          <div className={`drop-area${photo ? ' loaded' : ''}${dragging ? ' over' : ''}`}>
            {photo ? <img src={photo.url} alt={`Chosen photo: ${photo.name}`} /> : <span>Or drop a photo here</span>}
          </div>
        </div>
      </section>

      <section className="card">
        <h2><span className="step">2</span> Listen to the description</h2>
        <p className="banner" role="status">{describer.status}</p>
        <p className="summary" tabIndex={0}>
          {parts?.summary ?? (busy ? 'Analyzing image...' : 'Choose an image to hear a description.')}
        </p>
        <div className="actions">
          <button type="button" className="primary" disabled={!parts}
            onClick={speaking ? describer.stopReading : describer.readAloud}>
            {speaking ? 'Stop reading' : 'Read aloud'}
          </button>
          <button type="button" aria-expanded={detailsShown} onClick={describer.toggleDetails}>
            {detailsShown ? 'Hide detail' : 'Show more detail'}
          </button>
        </div>
        <label className="check">
          <input type="checkbox" checked={describer.autoRead}
            onChange={(event) => describer.setAutoRead(event.target.checked)} />
          Read new descriptions aloud automatically
        </label>
        {detailsShown && result && parts && (
          <div className="detail-box">
            {parts.extra.map((sentence, index) => <p key={index}>{sentence}</p>)}
            <p className="muted">{result.note}</p>
          </div>
        )}
      </section>

      <section className="card">
        <h2><span className="step">3</span> Keep it</h2>
        <div className="actions">
          <button type="button" disabled={!describer.canSave} onClick={() => void describer.save()}>
            {describer.alreadySaved ? 'Already in my history' : 'Save to my history'}
          </button>
          <Link className="btn" to="/history">My saved descriptions</Link>
        </div>
        <p className="muted">
          {username
            ? 'Saved descriptions are kept in your history.'
            : 'You are not signed in. Sign in to save descriptions.'}
        </p>
      </section>
    </main>
  )
}

/** Accepts a photo dropped anywhere on the page, and stops the browser opening it instead. */
function useDropAnywhere(load: (file: File) => void) {
  const [dragging, setDragging] = useState(false)

  useEffect(() => {
    const hasFiles = (event: DragEvent) => event.dataTransfer?.types.includes('Files')
    const onOver = (event: DragEvent) => {
      if (!hasFiles(event)) return
      event.preventDefault()
      setDragging(true)
    }
    const onLeave = (event: DragEvent) => {
      if (!event.relatedTarget) setDragging(false)
    }
    const onDrop = (event: DragEvent) => {
      if (!hasFiles(event)) return
      event.preventDefault()
      setDragging(false)
      const file = event.dataTransfer?.files[0]
      if (file) load(file)
    }
    window.addEventListener('dragover', onOver)
    window.addEventListener('dragleave', onLeave)
    window.addEventListener('drop', onDrop)
    return () => {
      window.removeEventListener('dragover', onOver)
      window.removeEventListener('dragleave', onLeave)
      window.removeEventListener('drop', onDrop)
    }
  }, [load])

  return dragging
}
