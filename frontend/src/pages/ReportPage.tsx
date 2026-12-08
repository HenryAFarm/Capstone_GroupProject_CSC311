import { useMemo, useRef } from 'react'
import { useAuth } from '../auth'
import { buildReport } from '../report'
import { useDescriptions } from '../useDescriptions'

export default function ReportPage() {
  const { username } = useAuth()
  const { descriptions, error } = useDescriptions()
  const preview = useRef<HTMLIFrameElement>(null)
  const html = useMemo(
    () => (descriptions ? buildReport(username ?? '', descriptions, new Date()) : null),
    [username, descriptions],
  )

  const download = () => {
    const url = URL.createObjectURL(new Blob([html!], { type: 'text/html' }))
    const link = document.createElement('a')
    link.href = url
    link.download = 'image-describer-report.html'
    link.click()
    URL.revokeObjectURL(url)
  }

  return (
    <main className="page wide">
      <h1>Report</h1>
      {error && <p className="banner" role="alert">{error}</p>}
      <div className="actions">
        <button type="button" className="primary" disabled={!html} onClick={download}>
          Save this report as a file...
        </button>
        <button type="button" disabled={!html} onClick={() => preview.current?.contentWindow?.print()}>
          Print
        </button>
      </div>
      {html && (
        <iframe ref={preview} className="report" title="Report preview" srcDoc={html}
          sandbox="allow-same-origin allow-modals" />
      )}
    </main>
  )
}
