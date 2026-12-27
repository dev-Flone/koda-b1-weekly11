import { useState } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

export default function Login() {
  const { user, login, register } = useAuth()
  const navigate = useNavigate()
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({ username: '', password: '', fullName: '', email: '', phone: '' })
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [busy, setBusy] = useState(false)
  if (user) return <Navigate to="/" replace />

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      if (mode === 'login') {
        await login(form.username, form.password)
        navigate('/')
      } else {
        const createdUser = await register({
          username: form.username,
          fullName: form.fullName,
          email: form.email,
          phone: form.phone || null,
          password: form.password,
        })
        setMode('login')
        setNotice(`Account created. Your employee number is ${createdUser.employeeNumber}.`)
      }
    } catch (err) {
      setError(err.response?.data?.message || err.response?.data?.error || 'Unable to complete the request.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="login-page">
      <section className="login-panel">
        <div className="brand login-brand"><span className="brand-mark">K</span><span>KodaDesk</span></div>
        <h1>{mode === 'login' ? 'Welcome back' : 'Create requester account'}</h1>
        <p className="muted">Manage internal requests from one workspace.</p>
        {notice && <div className="success-message" role="status">{notice}</div>}
        <form className="form-stack" onSubmit={submit}>
          {mode === 'register' && (
            <>
              <label>Full name<input value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} required /></label>
              <label>Email<input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required /></label>
              <label>Phone<input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} /></label>
            </>
          )}
          <label>Username<input value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} required /></label>
          <label>Password<input type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required /></label>
          {error && <div className="alert" role="alert">{error}</div>}
          <button className="primary-button" disabled={busy}>{busy ? 'Please wait...' : mode === 'login' ? 'Sign in' : 'Register'}</button>
        </form>
        <button className="text-button" onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setError(''); setNotice('') }}>
          {mode === 'login' ? 'Create a requester account' : 'Back to sign in'}
        </button>
      </section>
      <section className="login-aside">
        <div className="aside-number">12.4k</div>
        <p>service requests organized across internal teams</p>
      </section>
    </div>
  )
}
