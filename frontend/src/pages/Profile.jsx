import { useAuth } from '../auth/AuthContext'

export default function Profile() {
  const { user } = useAuth()
  return (
    <div>
      <div className="page-heading"><div><h1>My profile</h1><p>Signed-in account details</p></div></div>
      <section className="profile-card"><span className="avatar large">{user?.fullName?.slice(0, 1) || 'U'}</span><dl><dt>Full name</dt><dd>{user?.fullName}</dd><dt>Username</dt><dd>{user?.username}</dd><dt>Email</dt><dd>{user?.email}</dd><dt>Roles</dt><dd>{user?.roles?.join(', ')}</dd></dl></section>
    </div>
  )
}
