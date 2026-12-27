import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import api from '../services/api'
import { StatusBadge } from './Dashboard'

export default function Tickets() {
  const [tickets, setTickets] = useState([])
  const [categories, setCategories] = useState([])
  const [loading, setLoading] = useState(true)
  const [showCreate, setShowCreate] = useState(false)
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [form, setForm] = useState({ title: '', description: '', categoryId: '', ticketType: 'INCIDENT', priority: 'MEDIUM' })
  const navigate = useNavigate()

  async function load() {
    setLoading(true)
    try {
      const [ticketsRes, categoriesRes] = await Promise.all([api.get('/tickets', { params: { page: 0, size: 20 } }), api.get('/categories')])
      setTickets(ticketsRes.data.items || [])
      setCategories(categoriesRes.data || [])
    } catch (err) {
      setError(err.response?.data?.message || 'Could not load tickets')
    } finally { setLoading(false) }
  }
  useEffect(() => { load() }, [])

  async function createTicket(event) {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    try {
      await api.post('/tickets', { ...form, categoryId: Number(form.categoryId) })
      setShowCreate(false)
      setForm({ title: '', description: '', categoryId: '', ticketType: 'INCIDENT', priority: 'MEDIUM' })
      await load()
    } catch (err) {
      setError(err.response?.data?.message || 'Ticket could not be created')
    } finally { setSubmitting(false) }
  }

  return (
    <div>
      <div className="page-heading"><div><h1>Tickets</h1><p>Requests assigned to your workspace</p></div><button className="primary-button compact" onClick={() => setShowCreate(true)}>New ticket</button></div>
      {error && <div className="alert">{error}</div>}
      {loading ? <div className="loading-state">Loading tickets...</div> : tickets.length === 0 ? <div className="empty-state">No tickets yet.</div> : (
        <div className="table-wrap"><table><thead><tr><th>Ticket</th><th>Requester</th><th>Team</th><th>Assignee</th><th>Status</th><th>Priority</th></tr></thead>
          <tbody>{tickets.map((ticket) => <tr key={ticket.id} onClick={() => navigate(`/tickets/${ticket.id}`)}><td><strong>{ticket.ticketNumber}</strong><small>{ticket.title}</small></td><td>{ticket.requesterName}</td><td>{ticket.supportTeamName || '-'}</td><td>{ticket.assigneeName || 'Unassigned'}</td><td><StatusBadge value={ticket.status} /></td><td>{ticket.priority}</td></tr>)}</tbody>
        </table></div>
      )}
      {showCreate && <div className="modal-backdrop" role="presentation" onMouseDown={(e) => e.target === e.currentTarget && setShowCreate(false)}>
        <div className="modal" role="dialog" aria-modal="true"><div className="modal-heading"><h2>Create ticket</h2><button className="text-button" onClick={() => setShowCreate(false)}>Close</button></div>
          <form className="form-stack" onSubmit={createTicket}>
            <label>Title<input value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} maxLength={120} required /></label>
            <label>Description<textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} maxLength={2000} required /></label>
            <div className="form-grid"><label>Category<select value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })} required><option value="">Select category</option>{categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></label>
              <label>Type<select value={form.ticketType} onChange={(e) => setForm({ ...form, ticketType: e.target.value })}><option>INCIDENT</option><option>SERVICE_REQUEST</option></select></label>
              <label>Priority<select value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })}><option>LOW</option><option>MEDIUM</option><option>HIGH</option><option>CRITICAL</option></select></label></div>
            <button className="primary-button" disabled={submitting}>{submitting ? 'Creating...' : 'Create ticket'}</button>
          </form>
        </div>
      </div>}
    </div>
  )
}
