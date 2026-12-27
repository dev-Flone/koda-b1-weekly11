import { useEffect, useState } from 'react'
import api from '../services/api'

export default function Approvals() {
  const [items, setItems] = useState([])
  const [error, setError] = useState('')
  const [busyId, setBusyId] = useState(null)

  async function load() {
    try { const { data } = await api.get('/approvals', { params: { status: 'PENDING' } }); setItems(data.content || []) }
    catch (err) { setError(err.response?.data?.message || 'Could not load approvals') }
  }
  useEffect(() => { load() }, [])

  async function decide(id, approved) {
    setBusyId(id); setError('')
    let reason = ''
    if (!approved) {
      reason = window.prompt('Enter the rejection reason:')
      if (!reason?.trim()) { setBusyId(null); return }
    }
    try {
      await api.post(`/approvals/${id}/${approved ? 'approve' : 'reject'}`, { version: items.find((i) => i.id === id)?.version || 0, rejectionReason: reason || undefined })
      await load()
    } catch (err) { setError(err.response?.data?.message || 'Decision could not be saved') }
    finally { setBusyId(null) }
  }

  return (
    <div>
      <div className="page-heading"><div><h1>Approval requests</h1><p>Requests waiting for supervisor decision</p></div></div>
      {error && <div className="alert">{error}</div>}
      {items.length === 0 ? <div className="empty-state">No pending approvals.</div> : <div className="approval-list">{items.map((item) => <article key={item.id}><div><span className="approval-status">{item.status}</span><h2>{item.ticketNumber}</h2><p>{item.ticketTitle}</p><small>Requested by {item.requestedByName}</small></div><div className="approval-actions"><button className="secondary-button" disabled={busyId === item.id} onClick={() => decide(item.id, false)}>Reject</button><button className="primary-button compact" disabled={busyId === item.id} onClick={() => decide(item.id, true)}>Approve</button></div></article>)}</div>}
    </div>
  )
}
