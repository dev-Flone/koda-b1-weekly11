import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider, useAuth } from './auth/AuthContext'
import Shell from './components/Shell'
import Login from './pages/Login'
import Dashboard from './pages/Dashboard'
import Tickets from './pages/Tickets'
import TicketDetail from './pages/TicketDetail'
import Approvals from './pages/Approvals'
import Notifications from './pages/Notifications'
import Reports from './pages/Reports'
import Profile from './pages/Profile'
import Admin from './pages/Admin'
import CreateTicket from './pages/CreateTicket'
import SystemState from './components/SystemState'

export function Protected({ children }) {
  const { user, loading, sessionExpired, authError, retryCurrentUser } = useAuth()
  if (loading) return <SystemState kind="loading" />
  if (authError) return <SystemState kind="error" onRetry={retryCurrentUser} />
  if (!user) return <Navigate to={sessionExpired ? '/session-expired' : '/login'} replace />
  return children
}

function AppRoutes() {
  const { user } = useAuth()
  const isAdmin = user?.roles?.includes('ADMIN')
  const isSupervisor = user?.roles?.includes('SUPERVISOR')
  const canUseTickets = !isAdmin && user?.roles?.some((role) => ['REQUESTER', 'AGENT', 'SUPERVISOR'].includes(role))

  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/session-expired" element={<SystemState kind="expired" />} />
      <Route path="/access-denied" element={<SystemState kind="denied" />} />
      <Route element={<Protected><Shell /></Protected>}>
        <Route path="/" element={<Dashboard />} />
        <Route path="/tickets" element={canUseTickets ? <Tickets /> : <Navigate to="/access-denied" replace />} />
        <Route path="/tickets/new" element={!isAdmin && user?.roles?.includes('REQUESTER') ? <CreateTicket /> : <Navigate to="/access-denied" replace />} />
        <Route path="/tickets/:id" element={canUseTickets ? <TicketDetail /> : <Navigate to="/access-denied" replace />} />
        <Route path="/approvals" element={isSupervisor && !isAdmin ? <Approvals /> : <Navigate to="/access-denied" replace />} />
        <Route path="/approvals/:id" element={isSupervisor && !isAdmin ? <Approvals /> : <Navigate to="/access-denied" replace />} />
        <Route path="/reports" element={isSupervisor || isAdmin ? <Reports /> : <Navigate to="/access-denied" replace />} />
        <Route path="/notifications" element={<Notifications />} />
        <Route path="/profile" element={<Profile />} />
        <Route path="/admin/users/:userId" element={isAdmin ? <Admin /> : <Navigate to="/access-denied" replace />} />
        <Route path="/admin/teams/:teamId" element={isAdmin ? <Admin /> : <Navigate to="/access-denied" replace />} />
        <Route path="/admin/:section" element={isAdmin ? <Admin /> : <Navigate to="/access-denied" replace />} />
      </Route>
      <Route path="*" element={<SystemState kind="missing" />} />
    </Routes>
  )
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </BrowserRouter>
  )
}
