import { useNavigate } from "react-router-dom";
import { StatusBadge } from "./Dashboard";
import { useAuth } from "../auth/AuthContext";

export default function Profile() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const primaryRole = user?.roles?.[0] || "User";
  function signOut() {
    logout();
    navigate("/login");
  }

  return (
    <div>
      <div className="page-heading">
        <div>
          <h1>My Profile</h1>
          <p>Your account information and access.</p>
        </div>
        <button className="secondary-button" onClick={signOut}>
          Logout
        </button>
      </div>
      <section className="profile-detail-card">
        <div className="profile-detail-heading">
          <span className="avatar">{user?.fullName?.slice(0, 1) || "U"}</span>
          <div>
            <h2>{user?.fullName || user?.username}</h2>
            <div className="profile-role-badges">
              {user?.roles?.map((role) => (
                <StatusBadge key={role} value={role} />
              ))}
            </div>
          </div>
        </div>
        <dl className="profile-field-grid">
          <div>
            <dt>Full name</dt>
            <dd>{user?.fullName || "—"}</dd>
          </div>
          <div>
            <dt>Username</dt>
            <dd>{user?.username || "—"}</dd>
          </div>
          <div>
            <dt>Employee number</dt>
            <dd>{user?.employeeNumber || "Not available"}</dd>
          </div>
          <div>
            <dt>Email</dt>
            <dd>{user?.email || "Not available"}</dd>
          </div>
        </dl>
        <span className="sr-only">Primary role: {primaryRole}</span>
      </section>
    </div>
  );
}
