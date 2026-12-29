import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { UserPlus } from "lucide-react";
import api from "../services/api";

export default function TeamMembersDialog({ team, onClose, onEditTeam }) {
  const navigate = useNavigate();
  const [members, setMembers] = useState([]);
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showAdd, setShowAdd] = useState(false);
  const [role, setRole] = useState("AGENT");
  const [userId, setUserId] = useState("");
  const [pendingMember, setPendingMember] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [page, setPage] = useState(0);

  const loadMembers = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const { data } = await api.get(`/support-teams/${team.id}/members`);
      setMembers(data || []);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load team members");
    } finally {
      setLoading(false);
    }
  }, [team.id]);

  useEffect(() => {
    loadMembers();
  }, [loadMembers]);

  async function openAddMember() {
    setShowAdd(true);
    setError("");
    try {
      const { data } = await api.get("/users", {
        params: { role, active: true, page: 0, size: 100 },
      });
      setUsers(data.content || []);
      setUserId("");
    } catch (err) {
      setError(err.response?.data?.message || "Could not load eligible users");
    }
  }

  async function changeRole(nextRole) {
    setRole(nextRole);
    setUserId("");
    setError("");
    try {
      const { data } = await api.get("/users", {
        params: { role: nextRole, active: true, page: 0, size: 100 },
      });
      setUsers(data.content || []);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load eligible users");
    }
  }

  async function addMember(event) {
    event.preventDefault();
    if (!userId) return;
    setBusy(true);
    setError("");
    try {
      await api.post(`/support-teams/${team.id}/members`, {
        userId: Number(userId),
        memberRole: role,
      });
      setShowAdd(false);
      setNotice("Team member added.");
      await loadMembers();
    } catch (err) {
      setError(err.response?.data?.message || "Could not add team member");
    } finally {
      setBusy(false);
    }
  }

  async function deactivateMember() {
    if (!pendingMember) return;
    setBusy(true);
    setError("");
    try {
      await api.delete(
        `/support-teams/${team.id}/members/${pendingMember.userId}`,
      );
      setNotice(`${pendingMember.fullName} was removed from this team.`);
      setPendingMember(null);
      await loadMembers();
    } catch (err) {
      setError(
        err.response?.data?.message || "Could not deactivate membership",
      );
    } finally {
      setBusy(false);
    }
  }

  const activeMembers = members.filter((member) => member.active);
  const supervisors = activeMembers.filter(
    (member) => member.memberRole === "SUPERVISOR",
  ).length;
  const agents = activeMembers.filter(
    (member) => member.memberRole === "AGENT",
  ).length;
  const pageSize = 10;
  const pageCount = Math.max(1, Math.ceil(members.length / pageSize));
  const visibleMembers = members.slice(page * pageSize, (page + 1) * pageSize);

  return (
    <div className="team-detail-page">
      <button
        type="button"
        className="text-button team-detail-back"
        onClick={onClose || (() => navigate("/admin/teams"))}
      >
        <span aria-hidden="true">←</span> Back to Support Teams
      </button>
      <div className="team-detail-heading">
        <div>
          <h1>{team.name}</h1>
          <p>{team.description || team.code}</p>
        </div>
        <button className="secondary-button" onClick={onEditTeam}>
          Edit Team
        </button>
      </div>
      {error && (
        <div className="alert" role="alert">
          {error}
        </div>
      )}
      {notice && (
        <div className="success-message" role="status">
          {notice}
          <button className="text-button" onClick={() => setNotice("")}>
            Dismiss
          </button>
        </div>
      )}
      <section className="team-detail-summary">
        <div className="team-detail-summary-heading">
          <h2>Team summary</h2>
          <span
            className={`user-state ${team.active ? "is-active" : "is-inactive"}`}
          >
            <i />
            {team.active ? "Active" : "Inactive"}
          </span>
        </div>
        <p>
          {team.active
            ? "Routing is enabled for active categories."
            : "Routing is paused for this team."}{" "}
          Team members include {supervisors}{" "}
          {supervisors === 1 ? "supervisor" : "supervisors"} and {agents}{" "}
          {agents === 1 ? "agent" : "agents"}.
        </p>
      </section>
      <div className="team-detail-members-heading">
        <div>
          <h2>Members</h2>
          <p>Manage which users can access this team.</p>
        </div>
        <button className="primary-button" onClick={openAddMember}>
          <UserPlus size={16} /> Add Member
        </button>
      </div>
      <section className="team-detail-results">
        <div className="team-detail-table">
          <table>
            <thead>
              <tr>
                <th>Member</th>
                <th>Role</th>
                <th>Membership status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr>
                  <td colSpan={4} className="user-table-feedback">
                    Loading team members…
                  </td>
                </tr>
              ) : visibleMembers.length === 0 ? (
                <tr>
                  <td colSpan={4} className="user-table-feedback">
                    No team members yet.
                  </td>
                </tr>
              ) : (
                visibleMembers.map((member) => (
                  <tr key={member.id}>
                    <td>
                      <div className="user-identity">
                        <span className="user-avatar">
                          {member.fullName
                            ?.split(/\s+/)
                            .map((part) => part[0])
                            .slice(0, 2)
                            .join("")
                            .toUpperCase()}
                        </span>
                        <strong>{member.fullName}</strong>
                      </div>
                    </td>
                    <td>
                      <span className="user-role-chip">
                        <i />
                        {member.memberRole === "SUPERVISOR"
                          ? "Supervisor"
                          : "Agent"}
                      </span>
                    </td>
                    <td>
                      <span
                        className={`user-state ${member.active ? "is-active" : "is-inactive"}`}
                      >
                        <i />
                        {member.active ? "Active" : "Inactive"}
                      </span>
                    </td>
                    <td>
                      {member.active && (
                        <button
                          className="text-button"
                          onClick={() => setPendingMember(member)}
                        >
                          Deactivate
                        </button>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <div className="user-pagination team-detail-pagination">
          <span>
            Showing {members.length ? page * pageSize + 1 : 0}–
            {Math.min((page + 1) * pageSize, members.length)} of{" "}
            {members.length} members
          </span>
          <div className="user-pagination-controls">
            <label>
              Rows:{" "}
              <select aria-label="Rows per page" value="10" disabled>
                <option value="10">10</option>
              </select>
            </label>
            <button
              className="secondary-button"
              aria-label="Previous page"
              disabled={page === 0}
              onClick={() => setPage((value) => value - 1)}
            >
              ‹
            </button>
            <span className="user-current-page">{page + 1}</span>
            <button
              className="secondary-button"
              aria-label="Next page"
              disabled={page + 1 >= pageCount}
              onClick={() => setPage((value) => value + 1)}
            >
              ›
            </button>
          </div>
        </div>
      </section>
      {showAdd && (
        <div
          className="modal-backdrop nested-modal-backdrop"
          role="presentation"
        >
          <section
            className="modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="add-member-title"
          >
            <div className="modal-heading">
              <h2 id="add-member-title">Add team member</h2>
              <button
                className="text-button"
                disabled={busy}
                onClick={() => setShowAdd(false)}
              >
                Close
              </button>
            </div>
            {error && (
              <div className="alert" role="alert">
                {error}
              </div>
            )}
            <form className="form-stack" onSubmit={addMember}>
              <label>
                Team role
                <select
                  value={role}
                  onChange={(event) => changeRole(event.target.value)}
                >
                  <option value="AGENT">Agent</option>
                  <option value="SUPERVISOR">Supervisor</option>
                </select>
              </label>
              <label>
                Employee
                <select
                  value={userId}
                  onChange={(event) => setUserId(event.target.value)}
                  required
                >
                  <option value="">
                    Choose an active {role.toLowerCase()}
                  </option>
                  {users
                    .filter(
                      (user) =>
                        !members.some(
                          (member) =>
                            member.userId === user.id && member.active,
                        ),
                    )
                    .map((user) => (
                      <option key={user.id} value={user.id}>
                        {user.fullName} · {user.employeeNumber}
                      </option>
                    ))}
                </select>
              </label>
              {users.length === 0 && (
                <p className="muted">
                  No active users with this role are available.
                </p>
              )}
              <div className="modal-actions">
                <button
                  type="button"
                  className="secondary-button"
                  onClick={() => setShowAdd(false)}
                >
                  Cancel
                </button>
                <button className="primary-button" disabled={busy || !userId}>
                  {busy ? "Adding…" : "Add member"}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}
      {pendingMember && (
        <div
          className="modal-backdrop nested-modal-backdrop"
          role="presentation"
        >
          <section
            className="modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="deactivate-member-title"
          >
            <div className="modal-heading">
              <h2 id="deactivate-member-title">Deactivate membership?</h2>
              <button
                className="text-button"
                disabled={busy}
                onClick={() => setPendingMember(null)}
              >
                Close
              </button>
            </div>
            <p>
              {pendingMember.fullName} will no longer be assigned to {team.name}
              . Their account will stay active.
            </p>
            <div className="modal-actions">
              <button
                className="secondary-button"
                disabled={busy}
                onClick={() => setPendingMember(null)}
              >
                Cancel
              </button>
              <button
                className="danger-button"
                disabled={busy}
                onClick={deactivateMember}
              >
                {busy ? "Updating…" : "Deactivate membership"}
              </button>
            </div>
          </section>
        </div>
      )}
    </div>
  );
}
