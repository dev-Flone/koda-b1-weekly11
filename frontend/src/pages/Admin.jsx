import { useEffect, useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Search } from "lucide-react";
import api from "../services/api";
import UserManagement from "./UserManagement";
import AuditLogs from "./AuditLogs";
import TeamMembersDialog from "./TeamMembersDialog";

async function getTeamsWithMemberCounts() {
  const { data } = await api.get("/support-teams");
  const teams = data.content || data.items || data || [];
  const membershipResults = await Promise.allSettled(
    teams.map((team) =>
      api.get(`/support-teams/${team.id}/members`, {
        params: { activeOnly: true },
      }),
    ),
  );
  return teams.map((team, index) => ({
    ...team,
    memberCount:
      membershipResults[index].status === "fulfilled"
        ? membershipResults[index].value.data.length
        : null,
  }));
}

export default function Admin() {
  const { section, userId, teamId } = useParams();
  const navigate = useNavigate();
  const [rows, setRows] = useState([]);
  const [error, setError] = useState("");
  const [teams, setTeams] = useState([]);
  const [categoryEditorOpen, setCategoryEditorOpen] = useState(false);
  const [categoryBusy, setCategoryBusy] = useState(false);
  const [editingCategory, setEditingCategory] = useState(null);
  const [categoryForm, setCategoryForm] = useState({
    code: "",
    name: "",
    description: "",
    supportTeamId: "",
    requiresApproval: false,
  });
  const [teamEditorOpen, setTeamEditorOpen] = useState(false);
  const [editingTeam, setEditingTeam] = useState(null);
  const [teamForm, setTeamForm] = useState({
    code: "",
    name: "",
    description: "",
  });
  const [teamBusy, setTeamBusy] = useState(false);
  const [selectedTeam, setSelectedTeam] = useState(null);
  const [searchText, setSearchText] = useState("");
  const [teamFilter, setTeamFilter] = useState("");
  const [approvalFilter, setApprovalFilter] = useState("");
  const [statusFilter, setStatusFilter] = useState("");
  const [page, setPage] = useState(0);

  const filteredRows = useMemo(() => {
    const query = searchText.trim().toLowerCase();
    return rows.filter((row) => {
      const searchable =
        section === "categories"
          ? `${row.name || ""} ${row.code || ""} ${row.description || ""}`
          : `${row.name || ""} ${row.code || ""} ${row.description || ""}`;
      if (query && !searchable.toLowerCase().includes(query)) return false;
      if (
        section === "categories" &&
        teamFilter &&
        String(row.supportTeamId) !== teamFilter
      )
        return false;
      if (
        section === "categories" &&
        approvalFilter &&
        String(Boolean(row.requiresApproval)) !== approvalFilter
      )
        return false;
      if (statusFilter) {
        const isActive = row.active !== false;
        if (statusFilter === "active" && !isActive) return false;
        if (statusFilter === "inactive" && isActive) return false;
      }
      return true;
    });
  }, [rows, section, searchText, teamFilter, approvalFilter, statusFilter]);
  const pageSize = 10;
  const totalPages = Math.max(1, Math.ceil(filteredRows.length / pageSize));
  const pageRows = filteredRows.slice(page * pageSize, (page + 1) * pageSize);
  const pageDescription = {
    users: [
      "Manage employee accounts and role access.",
      "Manage employee accounts and role access.",
    ],
    categories: [
      "Configure ticket routing and supervisor approval requirements.",
      "Manage ticket routing and approval.",
    ],
    teams: [
      "Manage routing destinations and team membership.",
      "Manage team members and routing.",
    ],
    audit: [
      "Review read-only system events in chronological order.",
      "Review system activity.",
    ],
  }[section] || [
    "Administrative configuration and records.",
    "Administration and records.",
  ];

  useEffect(() => {
    setError("");
    setRows([]);
    if (teamId) {
      setSelectedTeam(null);
      api
        .get(`/support-teams/${teamId}`)
        .then(({ data }) => setSelectedTeam(data))
        .catch((err) =>
          setError(
            err.response?.data?.message || "Could not load support team",
          ),
        );
      return;
    }
    if (userId || section === "users" || section === "audit") return;
    if (section === "teams") {
      getTeamsWithMemberCounts()
        .then(setRows)
        .catch((err) =>
          setError(
            err.response?.data?.message || "Could not load support teams",
          ),
        );
      return;
    }
    const requests =
      section === "categories"
        ? [api.get("/categories"), api.get("/support-teams")]
        : [];
    if (requests.length === 0) return;
    Promise.all(requests)
      .then(([{ data }, teamResponse]) => {
        setRows(data.content || data.items || data || []);
        if (teamResponse)
          setTeams(
            teamResponse.data.content ||
              teamResponse.data.items ||
              teamResponse.data ||
              [],
          );
      })
      .catch((err) =>
        setError(err.response?.data?.message || "Could not load data"),
      );
  }, [section, teamId, userId]);

  useEffect(() => {
    if (page >= totalPages) setPage(Math.max(0, totalPages - 1));
  }, [page, totalPages]);

  function openCategoryEditor(category = null) {
    setEditingCategory(category);
    setCategoryForm(
      category
        ? {
            code: category.code,
            name: category.name,
            description: category.description || "",
            supportTeamId: String(category.supportTeamId || ""),
            requiresApproval: Boolean(category.requiresApproval),
          }
        : {
            code: "",
            name: "",
            description: "",
            supportTeamId: "",
            requiresApproval: false,
          },
    );
    setCategoryEditorOpen(true);
  }

  function openTeamEditor(team = null) {
    setEditingTeam(team);
    setTeamForm(
      team
        ? {
            code: team.code,
            name: team.name,
            description: team.description || "",
          }
        : { code: "", name: "", description: "" },
    );
    setTeamEditorOpen(true);
  }

  async function saveTeam(event) {
    event.preventDefault();
    setTeamBusy(true);
    setError("");
    try {
      const { data: savedTeam } = editingTeam
        ? await api.put(`/support-teams/${editingTeam.id}`, teamForm)
        : await api.post("/support-teams", teamForm);
      if (teamId) setSelectedTeam(savedTeam);
      setRows(await getTeamsWithMemberCounts());
      setTeamEditorOpen(false);
    } catch (err) {
      setError(
        err.response?.data?.message || "Support team could not be saved",
      );
    } finally {
      setTeamBusy(false);
    }
  }

  async function saveCategory(event) {
    event.preventDefault();
    setCategoryBusy(true);
    setError("");
    const payload = {
      ...categoryForm,
      supportTeamId: Number(categoryForm.supportTeamId),
    };
    try {
      if (editingCategory)
        await api.put(`/categories/${editingCategory.id}`, payload);
      else await api.post("/categories", payload);
      const { data } = await api.get("/categories");
      setRows(data.content || data.items || data || []);
      setCategoryEditorOpen(false);
    } catch (err) {
      setError(err.response?.data?.message || "Category could not be saved");
    } finally {
      setCategoryBusy(false);
    }
  }

  return (
    <div>
      {!userId && !teamId && (
        <div className="page-heading">
          <div>
            {section === "audit" && (
              <p className="page-kicker">System activity</p>
            )}
            <h1>
              {{
                users: "User Management",
                teams: "Support Teams",
                categories: "Categories",
                audit: "Audit Logs",
              }[section] || "Administration"}
            </h1>
            <p>
              <span className="admin-desktop-subtitle">
                {pageDescription[0]}
              </span>
              <span className="admin-mobile-subtitle">
                {pageDescription[1]}
              </span>
            </p>
          </div>
          {section === "categories" && (
            <button
              className="primary-button compact admin-create-action"
              onClick={() => openCategoryEditor()}
            >
              ＋ Create Category
            </button>
          )}
          {section === "teams" && (
            <button
              className="primary-button compact admin-create-action"
              onClick={() => openTeamEditor()}
            >
              ＋ Create Team
            </button>
          )}
        </div>
      )}
      {error && <div className="alert">{error}</div>}
      {teamId ? (
        selectedTeam ? (
          <TeamMembersDialog
            team={selectedTeam}
            standalone
            onClose={() => navigate("/admin/teams")}
            onEditTeam={() => openTeamEditor(selectedTeam)}
          />
        ) : !error ? (
          <div className="user-detail-loading">Loading support team…</div>
        ) : null
      ) : userId || section === "users" ? (
        <UserManagement userId={userId} />
      ) : section === "categories" || section === "teams" ? (
        <div className="admin-listing-page">
          <section className="admin-filter-toolbar">
            <label className="admin-list-search">
              <span>Search</span>
              <span className="admin-search-control">
                <Search size={17} />
                <input
                  placeholder={
                    section === "categories"
                      ? "Search categories"
                      : "Search support teams"
                  }
                  value={searchText}
                  onChange={(event) => {
                    setSearchText(event.target.value);
                    setPage(0);
                  }}
                />
              </span>
            </label>
            {section === "categories" && (
              <label>
                <span>Support team</span>
                <select
                  value={teamFilter}
                  onChange={(event) => {
                    setTeamFilter(event.target.value);
                    setPage(0);
                  }}
                >
                  <option value="">All teams</option>
                  {teams.map((team) => (
                    <option key={team.id} value={team.id}>
                      {team.name}
                    </option>
                  ))}
                </select>
              </label>
            )}
            {section === "categories" && (
              <label>
                <span>Approval required</span>
                <select
                  value={approvalFilter}
                  onChange={(event) => {
                    setApprovalFilter(event.target.value);
                    setPage(0);
                  }}
                >
                  <option value="">Any</option>
                  <option value="true">Yes</option>
                  <option value="false">No</option>
                </select>
              </label>
            )}
            <label>
              <span>{section === "teams" ? "Team status" : "Status"}</span>
              <select
                value={statusFilter}
                onChange={(event) => {
                  setStatusFilter(event.target.value);
                  setPage(0);
                }}
              >
                <option value="">All statuses</option>
                <option value="active">Active</option>
                <option value="inactive">Inactive</option>
              </select>
            </label>
            <button
              type="button"
              className="text-button admin-filter-reset"
              onClick={() => {
                setSearchText("");
                setTeamFilter("");
                setApprovalFilter("");
                setStatusFilter("");
                setPage(0);
              }}
            >
              Reset
            </button>
          </section>
          <section className="admin-list-results">
            <div className="table-wrap admin-table admin-resource-table">
              <table>
                <thead>
                  {section === "categories" ? (
                    <tr>
                      <th>Category name</th>
                      <th>Support team</th>
                      <th>Approval required</th>
                      <th>Status</th>
                      <th>Action</th>
                    </tr>
                  ) : (
                    <tr>
                      <th>Team name</th>
                      <th>Description</th>
                      <th>Members</th>
                      <th>Status</th>
                      <th>Action</th>
                    </tr>
                  )}
                </thead>
                <tbody>
                  {pageRows.length ? (
                    pageRows.map((row) =>
                      section === "categories" ? (
                        <tr key={row.id}>
                          <td>
                            <strong>{row.name}</strong>
                          </td>
                          <td>{row.supportTeamName || "—"}</td>
                          <td>{row.requiresApproval ? "Yes" : "No"}</td>
                          <td>
                            <span
                              className={`user-state ${(row.active ?? true) ? "is-active" : "is-inactive"}`}
                            >
                              <i />
                              {(row.active ?? true) ? "Active" : "Inactive"}
                            </span>
                          </td>
                          <td>
                            <button
                              className="text-button"
                              onClick={() => openCategoryEditor(row)}
                            >
                              Edit
                            </button>
                          </td>
                        </tr>
                      ) : (
                        <tr key={row.id}>
                          <td>
                            <button
                              className="text-button team-name-link"
                              onClick={() =>
                                navigate(`/admin/teams/${row.id}`, {
                                  state: { teamName: row.name },
                                })
                              }
                            >
                              {row.name}
                            </button>
                          </td>
                          <td>{row.description || "—"}</td>
                          <td>{row.memberCount ?? "—"}</td>
                          <td>
                            <span
                              className={`user-state ${row.active ? "is-active" : "is-inactive"}`}
                            >
                              <i />
                              {row.active ? "Active" : "Inactive"}
                            </span>
                          </td>
                          <td>
                            <button
                              className="text-button"
                              onClick={() =>
                                navigate(`/admin/teams/${row.id}`, {
                                  state: { teamName: row.name },
                                })
                              }
                            >
                              View Members
                            </button>
                          </td>
                        </tr>
                      ),
                    )
                  ) : (
                    <tr>
                      <td colSpan={5} className="user-table-feedback">
                        {section === "categories"
                          ? "No categories match these filters."
                          : "No support teams match these filters."}
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
            <div className="admin-mobile-resource-cards">
              {pageRows.map((row) =>
                section === "categories" ? (
                  <article className="admin-mobile-resource-card" key={row.id}>
                    <h2>{row.name}</h2>
                    <p>
                      {row.supportTeamName || "No support team"} <span>·</span>{" "}
                      {(row.active ?? true) ? "Active" : "Inactive"}
                    </p>
                    <small>
                      Requires approval: {row.requiresApproval ? "Yes" : "No"}
                    </small>
                    <button
                      className="secondary-button"
                      onClick={() => openCategoryEditor(row)}
                    >
                      Edit {row.name}
                    </button>
                  </article>
                ) : (
                  <article className="admin-mobile-resource-card" key={row.id}>
                    <h2>{row.name}</h2>
                    <p>{row.description || "No description"}</p>
                    <small>
                      {row.memberCount ?? "—"} members <span>·</span>{" "}
                      {row.active ? "Active" : "Inactive"}
                    </small>
                    <button
                      className="secondary-button"
                      onClick={() =>
                        navigate(`/admin/teams/${row.id}`, {
                          state: { teamName: row.name },
                        })
                      }
                    >
                      View Members
                    </button>
                  </article>
                ),
              )}
            </div>
            <div className="user-pagination admin-resource-pagination">
              <span>
                Showing {filteredRows.length ? page * pageSize + 1 : 0}–
                {Math.min((page + 1) * pageSize, filteredRows.length)} of{" "}
                {filteredRows.length}{" "}
                {section === "categories" ? "categories" : "teams"}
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
                  disabled={page + 1 >= totalPages}
                  onClick={() => setPage((value) => value + 1)}
                >
                  ›
                </button>
              </div>
            </div>
          </section>
        </div>
      ) : section === "audit" ? (
        <AuditLogs />
      ) : (
        <div className="empty-state">Administration section not found.</div>
      )}
      {categoryEditorOpen && (
        <div
          className="modal-backdrop"
          role="presentation"
          onMouseDown={(event) =>
            event.target === event.currentTarget &&
            !categoryBusy &&
            setCategoryEditorOpen(false)
          }
        >
          <div
            className="modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="category-dialog-title"
          >
            <div className="modal-heading">
              <h2 id="category-dialog-title">
                {editingCategory ? "Edit category" : "Create category"}
              </h2>
              <button
                className="text-button"
                disabled={categoryBusy}
                onClick={() => setCategoryEditorOpen(false)}
              >
                Close
              </button>
            </div>
            <form className="form-stack" onSubmit={saveCategory}>
              <label>
                Code
                <input
                  value={categoryForm.code}
                  onChange={(event) =>
                    setCategoryForm({
                      ...categoryForm,
                      code: event.target.value,
                    })
                  }
                  maxLength={50}
                  required
                />
              </label>
              <label>
                Name
                <input
                  value={categoryForm.name}
                  onChange={(event) =>
                    setCategoryForm({
                      ...categoryForm,
                      name: event.target.value,
                    })
                  }
                  maxLength={150}
                  required
                />
              </label>
              <label>
                Description
                <input
                  value={categoryForm.description}
                  onChange={(event) =>
                    setCategoryForm({
                      ...categoryForm,
                      description: event.target.value,
                    })
                  }
                  maxLength={255}
                />
              </label>
              <label>
                Support team
                <select
                  value={categoryForm.supportTeamId}
                  onChange={(event) =>
                    setCategoryForm({
                      ...categoryForm,
                      supportTeamId: event.target.value,
                    })
                  }
                  required
                >
                  <option value="">Choose team</option>
                  {teams.map((team) => (
                    <option key={team.id} value={team.id}>
                      {team.name}
                    </option>
                  ))}
                </select>
              </label>
              <label className="checkbox-field">
                <input
                  type="checkbox"
                  checked={categoryForm.requiresApproval}
                  onChange={(event) =>
                    setCategoryForm({
                      ...categoryForm,
                      requiresApproval: event.target.checked,
                    })
                  }
                />
                Require supervisor approval
              </label>
              <button className="primary-button" disabled={categoryBusy}>
                {categoryBusy
                  ? "Saving..."
                  : editingCategory
                    ? "Save changes"
                    : "Create category"}
              </button>
            </form>
          </div>
        </div>
      )}
      {teamEditorOpen && (
        <div
          className="modal-backdrop"
          role="presentation"
          onMouseDown={(event) =>
            event.target === event.currentTarget &&
            !teamBusy &&
            setTeamEditorOpen(false)
          }
        >
          <div
            className="modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="team-dialog-title"
          >
            <div className="modal-heading">
              <h2 id="team-dialog-title">
                {editingTeam ? "Edit Support Team" : "Create Support Team"}
              </h2>
              <button
                className="text-button"
                disabled={teamBusy}
                onClick={() => setTeamEditorOpen(false)}
              >
                Close
              </button>
            </div>
            <form className="form-stack" onSubmit={saveTeam}>
              <label>
                Team code
                <input
                  value={teamForm.code}
                  onChange={(event) =>
                    setTeamForm({ ...teamForm, code: event.target.value })
                  }
                  maxLength={50}
                  required
                />
              </label>
              <label>
                Team name
                <input
                  value={teamForm.name}
                  onChange={(event) =>
                    setTeamForm({ ...teamForm, name: event.target.value })
                  }
                  maxLength={150}
                  required
                />
              </label>
              <label>
                Description
                <textarea
                  value={teamForm.description}
                  onChange={(event) =>
                    setTeamForm({
                      ...teamForm,
                      description: event.target.value,
                    })
                  }
                  maxLength={255}
                />
              </label>
              <button className="primary-button" disabled={teamBusy}>
                {teamBusy
                  ? "Saving..."
                  : editingTeam
                    ? "Save Changes"
                    : "Create Team"}
              </button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
