import { Bell, ChevronDown, LayoutDashboard, LifeBuoy, LogOut, ShieldCheck, Ticket, Users } from 'lucide-react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

export default function Shell() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const roles = user?.roles || []
  const isRequester = roles.includes('REQUESTER')
  const isAgent = roles.includes('AGENT')
  const isSupervisor = roles.includes('SUPERVISOR')
  const isAdmin = roles.includes('ADMIN')

  const nav = [
    { to: '/', label: 'Dashboard', icon: LayoutDashboard, show: true },
    { to: '/tickets', label: isRequester ? 'My Tickets' : isAgent ? 'Assigned Tickets' : 'Team Tickets', icon: Ticket, show: true },
    { to: '/approvals', label: 'Approvals', icon: ShieldCheck, show: isSupervisor || isAdmin },
    { to: '/reports', label: 'Reports', icon: LifeBuoy, show: isSupervisor || isAdmin },
    { to: '/notifications', label: 'Notifications', icon: Bell, show: true },
  ]
  if (isAdmin) nav.push({ to: '/admin/users', label: 'Administration', icon: Users, show: true })

  function doLogout() {
    logout()
    navigate('/login')
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand"><span className="brand-mark">K</span><span>KodaDesk</span></div>
        <nav>
          {nav.filter((item) => item.show).map(({ to, label, icon: Icon }) => (
            <NavLink key={to} to={to} className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}>
              <Icon size={18} /><span>{label}</span>
            </NavLink>
          ))}
        </nav>
        <button className="profile-row" onClick={() => navigate('/profile')}>
          <span className="avatar">{user?.fullName?.slice(0, 1) || 'U'}</span>
          <span className="profile-copy"><strong>{user?.fullName || user?.username}</strong><small>{roles.join(', ')}</small></span>
          <ChevronDown size={16} />
        </button>
      </aside>
      <main className="workspace">
        <header className="topbar">
          <span className="workspace-name">Service Workspace</span>
          <div className="topbar-actions">
            <button className="icon-button" aria-label="Notifications" onClick={() => navigate('/notifications')}><Bell size={19} /></button>
            <button className="icon-button" aria-label="Logout" onClick={doLogout}><LogOut size={19} /></button>
          </div>
        </header>
        <div className="page"><Outlet /></div>
      </main>
    </div>
  )
}
