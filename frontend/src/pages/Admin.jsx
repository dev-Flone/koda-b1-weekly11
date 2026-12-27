import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import api from '../services/api'

const AVAILABLE_ROLES = ['REQUESTER', 'AGENT', 'SUPERVISOR', 'ADMIN']

export default function Admin() {
  const { section } = useParams()
  const [rows, setRows] = useState([])
  const [error, setError] = useState('')
  const [userIdInput, setUserIdInput] = useState('')
  const [roleUser, setRoleUser] = useState(null)
  const [selectedRoles, setSelectedRoles] = useState([])
  const [roleBusy, setRoleBusy] = useState(false)
  const [roleMessage, setRoleMessage] = useState('')

  useEffect(() => {
    setError('')
    setRows([])
    setRoleUser(null)
    setSelectedRoles([])
    setRoleMessage('')
    if (section === 'users') return
    const paths = { users: '/users', teams: '/support-teams', categories: '/categories', audit: '/audit-logs' }
    const path = paths[section]
    if (!path) return
    api.get(path).then(({ data }) => setRows(data.content || data.items || data || [])).catch((err) => setError(err.response?.data?.message || 'Could not load data'))
  }, [section])

  async function loadUserRoles(event) {
    event.preventDefault()
    const userId = Number(userIdInput)
    if (!Number.isInteger(userId) || userId <= 0) {
      setError('Enter a valid user ID.')
      return
    }

    setRoleBusy(true)
    setError('')
    setRoleMessage('')
    setRoleUser(null)
    try {
      const { data } = await api.get(`/users/${userId}/roles`)
      setRoleUser(data)
      setSelectedRoles(data.roles || [])
    } catch (err) {
      setError(err.response?.data?.message || 'Could not load user roles')
    } finally {
      setRoleBusy(false)
    }
  }

  function toggleRole(role) {
    setSelectedRoles((current) => current.includes(role)
      ? current.filter((item) => item !== role)
      : [...current, role])
  }

  async function saveUserRoles(event) {
    event.preventDefault()
    if (!roleUser || selectedRoles.length === 0) return

    setRoleBusy(true)
    setError('')
    setRoleMessage('')
    try {
      const { data } = await api.put(`/users/${roleUser.userId}/roles`, { roles: selectedRoles })
      setRoleUser(data)
      setSelectedRoles(data.roles || [])
      setRoleMessage('User roles updated successfully.')
    } catch (err) {
      setError(err.response?.data?.message || 'Could not update user roles')
    } finally {
      setRoleBusy(false)
    }
  }

  return (
    <div>
      <div className="page-heading"><div><h1>{section === 'audit' ? 'Audit logs' : section[0].toUpperCase() + section.slice(1)}</h1><p>{section === 'users' ? 'Manage user roles' : 'Administrative configuration and records'}</p></div></div>
      {error && <div className="alert">{error}</div>}
      {section === 'users' ? <>
        <section className="role-manager">
          <h2>Find user</h2>
          <form className="role-lookup" onSubmit={loadUserRoles}>
            <label htmlFor="role-user-id">User ID</label>
            <input id="role-user-id" type="number" min="1" step="1" value={userIdInput} onChange={(event) => setUserIdInput(event.target.value)} required />
            <button className="primary-button" disabled={roleBusy}>{roleBusy ? 'Loading...' : 'Load roles'}</button>
          </form>
        </section>
        {roleUser && <section className="role-manager role-editor">
          <h2>Roles for {roleUser.fullName}</h2>
          <p className="muted">{roleUser.username} / User ID {roleUser.userId}</p>
          {roleMessage && <div className="success-message">{roleMessage}</div>}
          <form className="form-stack" onSubmit={saveUserRoles}>
            <fieldset className="role-options">
              <legend>Assigned roles</legend>
              {AVAILABLE_ROLES.map((role) => <label key={role}>
                <input type="checkbox" checked={selectedRoles.includes(role)} onChange={() => toggleRole(role)} />
                <span>{role}</span>
              </label>)}
            </fieldset>
            <button className="primary-button" disabled={roleBusy || selectedRoles.length === 0}>{roleBusy ? 'Saving...' : 'Save roles'}</button>
          </form>
        </section>}
      </> : <div className="table-wrap"><table><thead><tr><th>Name / Action</th><th>Details</th><th>ID</th></tr></thead><tbody>{rows.length ? rows.map((row, index) => <tr key={row.id || index}><td><strong>{row.fullName || row.name || row.action || '-'}</strong></td><td>{row.description || row.entityType || row.status || '-'}</td><td>{row.id}</td></tr>) : <tr><td colSpan={3}>No records.</td></tr>}</tbody></table></div>}
    </div>
  )
}
