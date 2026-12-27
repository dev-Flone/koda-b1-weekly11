import { useState } from 'react'
import api from '../services/api'

export default function Reports() {
  const [kind, setKind] = useState('tickets')
  const [status, setStatus] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function download() {
    setBusy(true); setError('')
    try {
      const path = kind === 'tickets' ? '/reports/tickets' : '/reports/approvals'
      const params = status ? (kind === 'tickets' ? { status } : { status }) : {}
      const { data, headers } = await api.get(path, { params, responseType: 'blob' })
      const disposition = headers['content-disposition']
      const match = disposition?.match(/filename="([^"]+)"/)
      const filename = match?.[1] || `${kind}-report.csv`
      const url = URL.createObjectURL(new Blob([data], { type: 'text/csv;charset=UTF-8' }))
      const link = document.createElement('a')
      link.href = url; link.download = filename; link.click()
      URL.revokeObjectURL(url)
    } catch (err) { setError(err.response?.data?.message || 'Report could not be downloaded') }
    finally { setBusy(false) }
  }

  return (
    <div>
      <div className="page-heading"><div><h1>Reports</h1><p>Export filtered operational data</p></div></div>
      <section className="report-panel"><h2>CSV report</h2><div className="form-grid">
        <label>Report type<select value={kind} onChange={(e) => setKind(e.target.value)}><option value="tickets">Ticket report</option><option value="approvals">Approval report</option></select></label>
        <label>Status<select value={status} onChange={(e) => setStatus(e.target.value)}><option value="">All statuses</option>{kind === 'tickets' ? <><option>OPEN</option><option>IN_PROGRESS</option><option>RESOLVED</option><option>CANCELLED</option></> : <><option>PENDING</option><option>APPROVED</option><option>REJECTED</option></>}</select></label>
      </div>{error && <div className="alert">{error}</div>}<button className="primary-button" disabled={busy} onClick={download}>{busy ? 'Preparing...' : 'Download CSV'}</button></section>
    </div>
  )
}
