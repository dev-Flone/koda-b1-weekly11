import { useEffect, useState } from 'react'
import api from '../services/api'

export default function Notifications() {
  const [data, setData] = useState({ content: [] })
  const [count, setCount] = useState(0)
  const [error, setError] = useState('')

  async function load() {
    try {
      const [pageRes, countRes] = await Promise.all([api.get('/notifications'), api.get('/notifications/unread-count')])
      setData(pageRes.data)
      setCount(countRes.data?.count || 0)
    } catch (err) { setError(err.response?.data?.message || 'Could not load notifications') }
  }
  useEffect(() => { load() }, [])

  async function markRead(id) {
    await api.patch(`/notifications/${id}/read`)
    await load()
  }
  async function markAll() {
    await api.post('/notifications/read-all')
    await load()
  }

  return (
    <div>
      <div className="page-heading"><div><h1>Notifications</h1><p>{count} unread</p></div><button className="secondary-button" onClick={markAll}>Mark all as read</button></div>
      {error && <div className="alert">{error}</div>}
      <div className="notification-list">{data.content?.length ? data.content.map((item) => <article className={item.read ? '' : 'unread'} key={item.id}><span className="notification-dot" /><div><strong>{item.title}</strong><p>{item.message}</p><small>{item.createdAt ? new Date(item.createdAt).toLocaleString() : ''}</small></div>{!item.read && <button className="text-button" onClick={() => markRead(item.id)}>Mark read</button>}</article>) : <div className="empty-state">No notifications.</div>}</div>
    </div>
  )
}
