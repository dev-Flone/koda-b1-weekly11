import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Search } from "lucide-react";
import api from "../services/api";

const roles = ["REQUESTER", "AGENT", "SUPERVISOR", "ADMIN"];
const roleLabels = {
  REQUESTER: "Requester",
  AGENT: "Agent",
  SUPERVISOR: "Supervisor",
  ADMIN: "Admin",
};

function apiErrorMessage(err, fallback) {
  return err.response?.data?.detail || err.response?.data?.message || fallback;
}

function initials(name = "") {
  return name
    .trim()
    .split(/\s+/)
    .map((part) => part[0])
    .slice(0, 2)
    .join("")
    .toUpperCase();
}

export default function UserManagement({ userId }) {
  const navigate = useNavigate();
  const [data, setData] = useState({
    content: [],
    totalElements: 0,
    totalPages: 0,
  });
  const [searchText, setSearchText] = useState("");
  const [search, setSearch] = useState("");
  const [role, setRole] = useState("");
  const [active, setActive] = useState("");
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [detail, setDetail] = useState(null);
  const [selectedRoles, setSelectedRoles] = useState([]);
  const [rolesBusy, setRolesBusy] = useState(false);
  const [pendingStatus, setPendingStatus] = useState(false);
  const rolesChanged =
    detail &&
    [...selectedRoles].sort().join("|") !==
      [...(detail.roles || [])].sort().join("|");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const { data: result } = await api.get("/users", {
        params: {
          page,
          size: 10,
          search: search || undefined,
          role: role || undefined,
          active: active === "" ? undefined : active,
        },
      });
      setData(result);
    } catch (err) {
      setError(apiErrorMessage(err, "Could not load users"));
    } finally {
      setLoading(false);
    }
  }, [active, page, role, search]);

  useEffect(() => {
    setError("");
    setSuccess("");
    setPendingStatus(false);
    if (!userId) {
      setDetail(null);
      setSelectedRoles([]);
      load();
    }
  }, [load, userId]);

  useEffect(() => {
    if (!userId) return undefined;
    let cancelled = false;
    setLoading(true);
    setError("");
    setSuccess("");
    setPendingStatus(false);
    setDetail(null);
    setSelectedRoles([]);
    Promise.all([
      api.get(`/users/${userId}`),
      api.get(`/users/${userId}/roles`),
    ])
      .then(([userResult, roleResult]) => {
        if (cancelled) return;
        setDetail(userResult.data);
        setSelectedRoles(roleResult.data.roles || userResult.data.roles || []);
      })
      .catch((err) => {
        if (!cancelled)
          setError(apiErrorMessage(err, "Could not load user details"));
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [userId]);

  async function saveRoles() {
    if (!detail || selectedRoles.length === 0) return;
    setRolesBusy(true);
    setError("");
    setSuccess("");
    try {
      const { data: updated } = await api.put(`/users/${detail.id}/roles`, {
        roles: selectedRoles,
      });
      const updatedRoles = updated.roles || selectedRoles;
      setSelectedRoles(updatedRoles);
      setDetail((current) => ({
        ...current,
        roles: updatedRoles,
      }));
      setSuccess("Roles saved successfully.");
    } catch (err) {
      setError(apiErrorMessage(err, "Could not update user roles"));
    } finally {
      setRolesBusy(false);
    }
  }

  async function toggleActive() {
    if (!detail) return;
    setRolesBusy(true);
    setError("");
    setSuccess("");
    try {
      await api.patch(
        `/users/${detail.id}/${detail.active ? "deactivate" : "activate"}`,
      );
      const nextActive = !detail.active;
      setDetail((current) => ({ ...current, active: nextActive }));
      setSuccess(`Account ${nextActive ? "activated" : "deactivated"}.`);
      setPendingStatus(false);
    } catch (err) {
      setError(apiErrorMessage(err, "User status could not be updated"));
      setPendingStatus(false);
    } finally {
      setRolesBusy(false);
    }
  }

  if (userId) {
    return (
      <div className="admin-users-page user-detail-page">
        <button
          type="button"
          className="text-button user-back-link"
          onClick={() => navigate("/admin/users")}
        >
          <span aria-hidden="true">←</span> Back to User Management
        </button>
        {error && (
          <div className="alert" role="alert">
            {error}
          </div>
        )}
        {success && (
          <div className="success-message" role="status">
            {success}
          </div>
        )}
        {loading ? (
          <div className="user-detail-loading">Loading user details…</div>
        ) : detail ? (
          <>
            <div className="user-detail-heading">
              <div>
                <h1>{detail.fullName}</h1>
                <p>Employee account · {detail.employeeNumber}</p>
              </div>
              <button
                type="button"
                className="secondary-button"
                disabled={rolesBusy}
                onClick={() => setPendingStatus(true)}
              >
                {detail.active ? "Deactivate" : "Activate"}
              </button>
            </div>
            <div className="user-detail-grid">
              <section className="user-detail-card user-profile-card">
                <div className="user-profile-summary">
                  <span className="user-avatar">
                    {initials(detail.fullName)}
                  </span>
                  <div>
                    <h2>{detail.fullName}</h2>
                    <p>Employee record</p>
                  </div>
                  <span
                    className={`user-state ${detail.active ? "is-active" : "is-inactive"}`}
                  >
                    <i />
                    {detail.active ? "Active" : "Inactive"}
                  </span>
                </div>
                <dl className="user-profile-fields">
                  <div>
                    <dt>Full name</dt>
                    <dd>{detail.fullName || "—"}</dd>
                  </div>
                  <div>
                    <dt>Username</dt>
                    <dd>{detail.username || "—"}</dd>
                  </div>
                  <div>
                    <dt>Employee number</dt>
                    <dd>{detail.employeeNumber || "—"}</dd>
                  </div>
                  <div>
                    <dt>Email</dt>
                    <dd>{detail.email || "—"}</dd>
                  </div>
                  <div>
                    <dt>Support team</dt>
                    <dd>{detail.supportTeamName || "—"}</dd>
                  </div>
                </dl>
              </section>
              <section className="user-detail-card user-role-editor">
                <div>
                  <h2>Assigned roles</h2>
                  <p>
                    A user can hold multiple roles. Changes affect account
                    access.
                  </p>
                </div>
                <div className="user-role-options">
                  {roles.map((item) => (
                    <label
                      className={selectedRoles.includes(item) ? "selected" : ""}
                      key={item}
                    >
                      <input
                        type="checkbox"
                        checked={selectedRoles.includes(item)}
                        onChange={() =>
                          setSelectedRoles((current) =>
                            current.includes(item)
                              ? current.filter((value) => value !== item)
                              : [...current, item],
                          )
                        }
                      />
                      <span>{roleLabels[item]}</span>
                    </label>
                  ))}
                </div>
                <div className="user-detail-actions">
                  <button
                    type="button"
                    className="secondary-button"
                    onClick={() => navigate("/admin/users")}
                  >
                    Cancel
                  </button>
                  <button
                    type="button"
                    className="primary-button"
                    disabled={
                      rolesBusy || selectedRoles.length === 0 || !rolesChanged
                    }
                    onClick={saveRoles}
                  >
                    {rolesBusy ? "Saving…" : "Save Roles"}
                  </button>
                </div>
              </section>
            </div>
          </>
        ) : null}
        {pendingStatus && detail && (
          <div
            className="modal-backdrop"
            role="presentation"
            onMouseDown={(event) =>
              event.target === event.currentTarget && setPendingStatus(false)
            }
          >
            <section
              className="modal user-status-modal"
              role="dialog"
              aria-modal="true"
              aria-labelledby="user-status-title"
            >
              <div className="modal-heading">
                <h2 id="user-status-title">
                  {detail.active
                    ? "Deactivate user account?"
                    : "Activate user account?"}
                </h2>
                <button
                  className="text-button"
                  onClick={() => setPendingStatus(false)}
                >
                  Close
                </button>
              </div>
              <p>
                {detail.active
                  ? `This will prevent ${detail.fullName} from signing in. Their ticket and audit history will remain available.`
                  : `This will allow ${detail.fullName} to sign in again.`}
              </p>
              <div className="modal-actions">
                <button
                  className="secondary-button"
                  onClick={() => setPendingStatus(false)}
                >
                  Cancel
                </button>
                <button
                  className={detail.active ? "danger-button" : "primary-button"}
                  disabled={rolesBusy}
                  onClick={toggleActive}
                >
                  {rolesBusy
                    ? "Updating…"
                    : detail.active
                      ? "Deactivate account"
                      : "Activate account"}
                </button>
              </div>
            </section>
          </div>
        )}
      </div>
    );
  }

  const rows = data.content || [];
  const totalPages = Math.max(1, data.totalPages || 0);
  const firstRow = data.totalElements ? page * 10 + 1 : 0;
  const lastRow = data.totalElements
    ? Math.min(page * 10 + rows.length, data.totalElements)
    : 0;

  return (
    <div className="admin-users-page">
      {error && (
        <div className="alert" role="alert">
          {error}
        </div>
      )}
      {success && (
        <div className="success-message" role="status">
          {success}
        </div>
      )}
      <section className="user-management-card">
        <div className="user-management-toolbar">
          <label className="user-search">
            <span className="user-search-label">Search</span>
            <span className="user-search-control">
              <Search size={17} />
              <input
                aria-label="Search users"
                placeholder="Search name, username, or email"
                value={searchText}
                onChange={(event) => setSearchText(event.target.value)}
                onKeyDown={(event) => {
                  if (event.key === "Enter") {
                    event.preventDefault();
                    setPage(0);
                    setSearch(searchText.trim());
                  }
                }}
              />
            </span>
          </label>
          <div className="user-filters">
            <label>
              <span>Role</span>
              <select
                value={role}
                onChange={(event) => {
                  setPage(0);
                  setRole(event.target.value);
                }}
              >
                <option value="">All roles</option>
                {roles.map((item) => (
                  <option key={item} value={item}>
                    {roleLabels[item]}
                  </option>
                ))}
              </select>
            </label>
            <label>
              <span>Account status</span>
              <select
                value={active}
                onChange={(event) => {
                  setPage(0);
                  setActive(event.target.value);
                }}
              >
                <option value="">All statuses</option>
                <option value="true">Active</option>
                <option value="false">Inactive</option>
              </select>
            </label>
            <button
              type="button"
              className="text-button user-reset"
              onClick={() => {
                setSearchText("");
                setSearch("");
                setRole("");
                setActive("");
                setPage(0);
              }}
            >
              Reset
            </button>
          </div>
        </div>
        <div className="user-results-panel">
          <div className="table-wrap admin-table user-table">
            <table>
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Username</th>
                  <th>Employee no.</th>
                  <th>Email</th>
                  <th>Roles</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {loading ? (
                  <tr>
                    <td colSpan={7} className="user-table-feedback">
                      Loading users…
                    </td>
                  </tr>
                ) : rows.length === 0 ? (
                  <tr>
                    <td colSpan={7} className="user-table-feedback">
                      No users match these filters.
                    </td>
                  </tr>
                ) : (
                  rows.map((user) => (
                    <tr key={user.id}>
                      <td>
                        <div className="user-identity">
                          <span className="user-avatar">
                            {initials(user.fullName || user.username)}
                          </span>
                          <strong>{user.fullName}</strong>
                        </div>
                      </td>
                      <td>{user.username}</td>
                      <td>{user.employeeNumber}</td>
                      <td>{user.email}</td>
                      <td>
                        <div className="user-role-list">
                          {(user.roles || []).map((item) => (
                            <span className="user-role-chip" key={item}>
                              <i />
                              {roleLabels[item] || item}
                            </span>
                          ))}
                        </div>
                      </td>
                      <td>
                        <span
                          className={`user-state ${user.active ? "is-active" : "is-inactive"}`}
                        >
                          <i />
                          {user.active ? "Active" : "Inactive"}
                        </span>
                      </td>
                      <td>
                        <button
                          type="button"
                          className="text-button user-detail-link"
                          onClick={() =>
                            navigate(`/admin/users/${user.id}`, {
                              state: { userName: user.fullName },
                            })
                          }
                        >
                          View detail
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
          <div className="user-pagination">
            <span>
              Showing {firstRow}–{lastRow} of {data.totalElements} users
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
                disabled={page === 0 || loading}
                onClick={() => setPage((value) => value - 1)}
              >
                ‹
              </button>
              <span className="user-current-page">{page + 1}</span>
              <button
                className="secondary-button"
                aria-label="Next page"
                disabled={loading || page + 1 >= totalPages}
                onClick={() => setPage((value) => value + 1)}
              >
                ›
              </button>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
