import { createContext, useContext, useEffect, useMemo, useState } from 'react'
import api, { setAccessToken } from '../services/api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const onUnauthorized = () => {
      setAccessToken(null)
      setUser(null)
    }
    window.addEventListener('kodadesk:unauthorized', onUnauthorized)
    setLoading(false)
    return () => window.removeEventListener('kodadesk:unauthorized', onUnauthorized)
  }, [])

  async function login(username, password) {
    const { data } = await api.post('/auth/login', { username, password })
    setAccessToken(data.accessToken)
    setUser(data.user)
    return data.user
  }

  async function register(payload) {
    const { data } = await api.post('/auth/register', payload)
    return data
  }

  function logout() {
    setAccessToken(null)
    setUser(null)
  }

  const value = useMemo(() => ({ user, loading, login, register, logout }), [user, loading])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}
