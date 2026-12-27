import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import api from '../services/api'
import { useAuth } from '../auth/AuthContext'
import { StatusBadge } from './Dashboard'

export default function TicketDetail() {
  const { id } = useParams()
  const [ticket, setTicket] = useState(null)
  const [histories, setHistories] = useState([])
  const [error, setError] = useState('')
  const [agents, setAgents] = useState([])
  const [assigneeId, setAssigneeId] = useState('')
  const [assigning, setAssigning] = useState(false)
  const [assignError, setAssignError] = useState('')
  const [assignMessage, setAssignMessage] = useState('')
  const [workflowAction, setWorkflowAction] = useState(null)
  const [workflowText, setWorkflowText] = useState('')
  const [workflowBusy, setWorkflowBusy] = useState(false)
  const [workflowError, setWorkflowError] = useState('')
  const [workflowMessage, setWorkflowMessage] = useState('')
  const { user } = useAuth()
  const roles = user?.roles || []
  const isSupervisor = roles.includes('SUPERVISOR')
  const isAgent = roles.includes('AGENT')
  const isRequester = roles.includes('REQUESTER')

  useEffect(() => {
    Promise.all([api.get(`/tickets/${id}`), api.get(`/tickets/${id}/histories`)])
      .then(([ticketRes, historyRes]) => {
        setTicket(ticketRes.data)
        setHistories(historyRes.data || [])
        if (isSupervisor && ticketRes.data.status === 'OPEN') {
          api.get(`/tickets/${id}/assignable-agents`)
            .then(({ data }) => setAgents(data || []))
            .catch((err) => setAssignError(err.response?.data?.message || 'Could not load team agents'))
        }
      })
      .catch((err) => setError(err.response?.data?.message || 'Could not load ticket'))
  }, [id, isSupervisor])

  async function assignTicket(event) {
    event.preventDefault()
    if (!assigneeId) return
    setAssigning(true)
    setAssignError('')
    setAssignMessage('')
    try {
      const { data } = await api.post(`/tickets/${id}/assign`, {
        assigneeId: Number(assigneeId),
        version: ticket.version,
      })
      setTicket(data)
      setAssignMessage('Ticket assigned successfully.')
      const { data: history } = await api.get(`/tickets/${id}/histories`)
      setHistories(history || [])
    } catch (err) {
      setAssignError(err.response?.data?.message || 'Could not assign ticket')
    } finally {
      setAssigning(false)
    }
  }

  async function refreshTicket() {
    const [ticketRes, historyRes] = await Promise.all([
      api.get(`/tickets/${id}`),
      api.get(`/tickets/${id}/histories`),
    ])
    setTicket(ticketRes.data)
    setHistories(historyRes.data || [])
  }

  async function runQuickAction(action) {
    setWorkflowBusy(true)
    setWorkflowError('')
    setWorkflowMessage('')
    try {
      await api.post(`/tickets/${id}/${action}`)
      await refreshTicket()
      setWorkflowMessage('Ticket updated successfully.')
    } catch (err) {
      setWorkflowError(err.response?.data?.message || 'Could not update ticket')
    } finally {
      setWorkflowBusy(false)
    }
  }

  async function submitWorkflowAction(event) {
    event.preventDefault()
    if (!workflowAction || !workflowText.trim()) return
    setWorkflowBusy(true)
    setWorkflowError('')
    setWorkflowMessage('')
    try {
      const body = workflowAction === 'resolve'
        ? { resolutionSummary: workflowText.trim() }
        : { reason: workflowText.trim() }
      await api.post(`/tickets/${id}/${workflowAction}`, body)
      await refreshTicket()
      setWorkflowAction(null)
      setWorkflowText('')
      setWorkflowMessage('Ticket updated successfully.')
    } catch (err) {
      setWorkflowError(err.response?.data?.message || 'Could not update ticket')
    } finally {
      setWorkflowBusy(false)
    }
  }

  const workflowLabels = {
    hold: { title: 'Put ticket on hold', label: 'Reason for hold', submit: 'Put on hold' },
    resolve: { title: 'Resolve ticket', label: 'Resolution summary', submit: 'Resolve ticket' },
    cancel: { title: 'Cancel ticket', label: 'Cancellation reason', submit: 'Cancel ticket' },
  }

  if (error) return <div className="alert">{error}</div>
  if (!ticket) return <div className="loading-state">Loading ticket...</div>
  return (
    <div>
      <div className="page-heading"><div><p className="ticket-number">{ticket.ticketNumber}</p><h1>{ticket.title}</h1></div><StatusBadge value={ticket.status} /></div>
      <div className="detail-grid">
        <section className="detail-main"><h2>Description</h2><p>{ticket.description}</p><h2>Activity</h2>{histories.length ? <div className="timeline">{histories.map((item) => <article key={item.id}><strong>{item.action}</strong><p>{item.details || item.statusFrom ? `${item.statusFrom || ''} → ${item.statusTo || ''}` : 'Activity recorded'}</p><small>{item.createdAt ? new Date(item.createdAt).toLocaleString() : ''}</small></article>)}</div> : <div className="empty-state">No activity recorded.</div>}</section>
        <aside className="detail-meta"><dl><dt>Requester</dt><dd>{ticket.requesterName}</dd><dt>Category</dt><dd>{ticket.categoryName}</dd><dt>Support team</dt><dd>{ticket.supportTeamName || '-'}</dd><dt>Assignee</dt><dd>{ticket.assigneeName || 'Unassigned'}</dd><dt>Priority</dt><dd>{ticket.priority}</dd></dl>
          {(workflowError || workflowMessage) && <div className={workflowError ? 'alert' : 'success-message'}>{workflowError || workflowMessage}</div>}
          {isAgent && <section className="workflow-actions" aria-label="Agent ticket actions">
            <h2>Work actions</h2>
            {ticket.status === 'OPEN' && <button className="primary-button" disabled={workflowBusy} onClick={() => runQuickAction('start')}>{workflowBusy ? 'Updating...' : 'Start working'}</button>}
            {ticket.status === 'IN_PROGRESS' && <><button className="secondary-button" disabled={workflowBusy} onClick={() => { setWorkflowAction('hold'); setWorkflowText(''); setWorkflowError('') }}>Put on hold</button><button className="primary-button" disabled={workflowBusy} onClick={() => { setWorkflowAction('resolve'); setWorkflowText(''); setWorkflowError('') }}>Resolve ticket</button></>}
            {ticket.status === 'PENDING' && <button className="primary-button" disabled={workflowBusy} onClick={() => runQuickAction('continue')}>{workflowBusy ? 'Updating...' : 'Continue working'}</button>}
          </section>}
          {isRequester && <section className="workflow-actions" aria-label="Requester ticket actions">
            <h2>Requester actions</h2>
            {ticket.status === 'RESOLVED' && <><button className="primary-button" disabled={workflowBusy} onClick={() => runQuickAction('confirm')}>{workflowBusy ? 'Updating...' : 'Confirm resolution'}</button><button className="secondary-button" disabled={workflowBusy} onClick={() => runQuickAction('reopen')}>Reopen ticket</button></>}
            {ticket.status === 'OPEN' && <button className="secondary-button" disabled={workflowBusy} onClick={() => { setWorkflowAction('cancel'); setWorkflowText(''); setWorkflowError('') }}>Cancel ticket</button>}
          </section>}
          {isSupervisor && ['OPEN', 'IN_PROGRESS'].includes(ticket.status) && <section className="workflow-actions" aria-label="Supervisor ticket actions">
            <h2>Supervisor actions</h2>
            <button className="secondary-button" disabled={workflowBusy} onClick={() => { setWorkflowAction('cancel'); setWorkflowText(''); setWorkflowError('') }}>Cancel ticket</button>
          </section>}
          {isSupervisor && ticket.status === 'OPEN' && <form className="assignment-form" onSubmit={assignTicket}>
            <h2>{ticket.assigneeName ? 'Reassign agent' : 'Assign agent'}</h2>
            {assignError && <div className="alert">{assignError}</div>}
            {assignMessage && <div className="success-message">{assignMessage}</div>}
            <label htmlFor="ticket-assignee">Team agent</label>
            <select id="ticket-assignee" value={assigneeId} onChange={(event) => setAssigneeId(event.target.value)} required>
              <option value="">Select an agent</option>
              {agents.map((agent) => <option key={agent.id} value={agent.id}>{agent.fullName} ({agent.username})</option>)}
            </select>
            <button className="primary-button" disabled={assigning || !assigneeId || agents.length === 0}>{assigning ? 'Assigning...' : ticket.assigneeName ? 'Reassign ticket' : 'Assign ticket'}</button>
          </form>}
        </aside>
      </div>
      {workflowAction && <div className="modal-backdrop" role="presentation" onMouseDown={(event) => event.target === event.currentTarget && !workflowBusy && setWorkflowAction(null)}>
        <div className="modal" role="dialog" aria-modal="true" aria-labelledby="workflow-modal-title">
          <div className="modal-heading"><h2 id="workflow-modal-title">{workflowLabels[workflowAction].title}</h2><button className="text-button" disabled={workflowBusy} onClick={() => setWorkflowAction(null)}>Close</button></div>
          <form className="form-stack" onSubmit={submitWorkflowAction}>
            <label>{workflowLabels[workflowAction].label}<textarea value={workflowText} onChange={(event) => setWorkflowText(event.target.value)} maxLength={workflowAction === 'resolve' ? 5000 : 2000} required /></label>
            <button className="primary-button" disabled={workflowBusy || !workflowText.trim()}>{workflowBusy ? 'Updating...' : workflowLabels[workflowAction].submit}</button>
          </form>
        </div>
      </div>}
    </div>
  )
}
