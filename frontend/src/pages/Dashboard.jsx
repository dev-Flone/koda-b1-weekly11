import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import api from '../services/api'

export default function Dashboard() {
  const [summary, setSummary] = useState(null)
  const [tickets, setTickets] = useState([])
  const [error, setError] = useState('')
  const navigate = useNavigate()

  useEffect(() => {
    Promise.all([api.get('/tickets/summary'), api.get('/tickets', { params: { page: 0, size: 6 } })])
      .then(([summaryRes, ticketRes]) => { setSummary(summaryRes.data); setTickets(ticketRes.data.items || []) })
      .catch((err) => setError(err.response?.data?.message || 'Could not load dashboard data'))
  }, [])

  return (
    <div>
      <div className="page-heading"><div><h1>Dashboard</h1><p>Today’s service operations</p></div></div>
      {error && <div className="alert">{error}</div>}
      {summary && (
        <section className="summary-grid">
          <article className="summary-main"><span>Total tickets</span><strong>{summary.total}</strong><small>{summary.counts?.OPEN || 0} currently open</small></article>
          {['OPEN', 'IN_PROGRESS', 'RESOLVED', 'CANCELLED'].map((status) => (
            <article className="summary-item" key={status}><span>{status.replace('_', ' ')}</span><strong>{summary.counts?.[status] || 0}</strong></article>
          ))}
        </section>
      )}
      <section className="table-section">
        <div className="section-heading"><h2>Recent tickets</h2><button className="text-button" onClick={() => navigate('/tickets')}>View all</button></div>
        {tickets.length === 0 ? <div className="empty-state">No tickets to display.</div> : (
          <div className="table-wrap"><table><thead><tr><th>Ticket</th><th>Requester</th><th>Category</th><th>Status</th><th>Priority</th></tr></thead>
            <tbody>{tickets.map((ticket) => <tr key={ticket.id} onClick={() => navigate(`/tickets/${ticket.id}`)}><td><strong>{ticket.ticketNumber}</strong><small>{ticket.title}</small></td><td>{ticket.requesterName}</td><td>{ticket.categoryName}</td><td><StatusBadge value={ticket.status} /></td><td>{ticket.priority}</td></tr>)}</tbody>
          </table></div>
        )}
      </section>
    </div>
  )
}

export function StatusBadge({ value }) {
  return <span className={`status-badge status-${String(value).toLowerCase()}`}>{String(value).replace('_', ' ')}</span>
}
