import { useCallback, useEffect, useRef, useState } from "react";
import { Filter, Search, X } from "lucide-react";
import api from "../services/api";

const actions = [
  ["LOGIN_SUCCESS", "Login succeeded"],
  ["LOGIN_FAILED", "Login failed"],
  ["TICKET_CREATED", "Ticket created"],
  ["TICKET_STATUS_CHANGED", "Ticket status changed"],
  ["TICKET_ASSIGNED", "Ticket assigned"],
  ["TICKET_REASSIGNED", "Ticket reassigned"],
  ["APPROVAL_APPROVED", "Approval approved"],
  ["APPROVAL_REJECTED", "Approval rejected"],
  ["USER_ACTIVATED", "User activated"],
  ["USER_DEACTIVATED", "User deactivated"],
  ["USER_ROLE_CHANGED", "User role changed"],
  ["SUPPORT_TEAM_CHANGED", "Support team changed"],
  ["CATEGORY_CREATED", "Category created"],
  ["CATEGORY_UPDATED", "Category updated"],
  ["CATEGORY_CHANGED", "Category changed"],
  ["REPORT_EXPORT_REQUESTED", "Report export requested"],
];
const entityTypes = [
  "USER",
  "TICKET",
  "TICKET_APPROVAL",
  "SUPPORT_TEAM",
  "CATEGORY",
  "REPORT",
];

function dateBounds(range) {
  if (!range) return {};
  const now = new Date();
  if (range === "today") {
    const values = Object.fromEntries(
      new Intl.DateTimeFormat("en-CA", {
        timeZone: "Asia/Jakarta",
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
      })
        .formatToParts(now)
        .map((part) => [part.type, part.value]),
    );
    return {
      from: new Date(
        Date.UTC(
          Number(values.year),
          Number(values.month) - 1,
          Number(values.day),
          -7,
        ),
      ).toISOString(),
    };
  }
  const days = range === "7days" ? 7 : 30;
  return {
    from: new Date(now.getTime() - days * 24 * 60 * 60 * 1000).toISOString(),
  };
}

function formatDate(value) {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "—";
  const formatted = new Intl.DateTimeFormat("en-GB", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    hourCycle: "h23",
    timeZone: "Asia/Jakarta",
  }).format(date);
  return `${formatted} WIB`;
}

function formatAction(value) {
  const knownAction = actions.find(([action]) => action === value);
  if (knownAction) return knownAction[1];
  return (value || "Unknown action")
    .toLowerCase()
    .replaceAll("_", " ")
    .replace(/\b\w/g, (letter) => letter.toUpperCase());
}

export default function AuditLogs() {
  const [page, setPage] = useState(0);
  const [filters, setFilters] = useState({
    search: "",
    action: "",
    entityType: "",
    actorId: "",
    dateRange: "",
  });
  const [draftFilters, setDraftFilters] = useState(filters);
  const [filterDialogOpen, setFilterDialogOpen] = useState(false);
  const [actors, setActors] = useState([]);
  const [result, setResult] = useState({
    content: [],
    totalElements: 0,
    totalPages: 0,
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const requestSequence = useRef(0);

  const load = useCallback(async () => {
    const requestId = ++requestSequence.current;
    try {
      const { data } = await api.get("/audit-logs", {
        params: {
          page,
          size: 10,
          sortBy: "createdAt",
          direction: "DESC",
          search: filters.search || undefined,
          action: filters.action || undefined,
          entityType: filters.entityType || undefined,
          actorId: filters.actorId || undefined,
          ...dateBounds(filters.dateRange),
        },
      });
      if (requestId === requestSequence.current) setResult(data);
    } catch (err) {
      if (requestId === requestSequence.current)
        setError(
          err.response?.data?.detail ||
            err.response?.data?.message ||
            "Audit logs could not be loaded.",
        );
    } finally {
      if (requestId === requestSequence.current) setLoading(false);
    }
  }, [filters, page]);

  useEffect(() => {
    let active = true;
    Promise.resolve().then(() => {
      if (active) load();
    });
    return () => {
      active = false;
      requestSequence.current += 1;
    };
  }, [load]);

  useEffect(() => {
    let active = true;
    api
      .get("/users", { params: { page: 0, size: 100 } })
      .then(({ data }) => {
        if (active) setActors(data.content || []);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  function setFilter(key, value) {
    setLoading(true);
    setError("");
    setPage(0);
    setFilters((current) => ({ ...current, [key]: value }));
    setDraftFilters((current) => ({ ...current, [key]: value }));
  }

  function resetFilters() {
    const empty = {
      search: "",
      action: "",
      entityType: "",
      actorId: "",
      dateRange: "",
    };
    setLoading(true);
    setError("");
    setPage(0);
    setFilters(empty);
    setDraftFilters(empty);
  }

  function updateDraft(key, value) {
    setDraftFilters((current) => ({ ...current, [key]: value }));
  }

  const entries = result.content || [];
  const totalPages = Math.max(result.totalPages || 0, 1);
  const first = result.totalElements ? page * 10 + 1 : 0;
  const last = result.totalElements
    ? Math.min(page * 10 + entries.length, result.totalElements)
    : 0;

  return (
    <section className="audit-log-card">
      <div className="audit-filter-bar">
        <label className="audit-search">
          <span>Search</span>
          <span className="audit-search-control">
            <Search size={17} />
            <input
              placeholder="Search action, actor, or entity"
              value={filters.search}
              onChange={(event) => setFilter("search", event.target.value)}
              aria-label="Search action, actor, or entity"
            />
          </span>
        </label>
        <label>
          <span>Action</span>
          <select
            value={filters.action}
            onChange={(event) => setFilter("action", event.target.value)}
          >
            <option value="">All actions</option>
            {actions.map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        </label>
        <label>
          <span>Entity type</span>
          <select
            value={filters.entityType}
            onChange={(event) => setFilter("entityType", event.target.value)}
          >
            <option value="">All entities</option>
            {entityTypes.map((value) => (
              <option key={value} value={value}>
                {value.replaceAll("_", " ")}
              </option>
            ))}
          </select>
        </label>
        <label>
          <span>Actor</span>
          <select
            value={filters.actorId}
            onChange={(event) => setFilter("actorId", event.target.value)}
          >
            <option value="">All actors</option>
            {actors.map((actor) => (
              <option key={actor.id} value={actor.id}>
                {actor.fullName || actor.username}
              </option>
            ))}
          </select>
        </label>
        <label>
          <span>Date range</span>
          <select
            value={filters.dateRange}
            onChange={(event) => setFilter("dateRange", event.target.value)}
          >
            <option value="">Any date</option>
            <option value="today">Today</option>
            <option value="7days">Last 7 days</option>
            <option value="30days">Last 30 days</option>
          </select>
        </label>
        <button
          type="button"
          className="text-button audit-filter-reset"
          onClick={resetFilters}
        >
          Reset
        </button>
      </div>
      <div className="audit-mobile-controls">
        <label className="audit-search">
          <span>Search</span>
          <span className="audit-search-control">
            <Search size={17} />
            <input
              placeholder="Search action, actor, or entity"
              value={filters.search}
              onChange={(event) => setFilter("search", event.target.value)}
              aria-label="Search action, actor, or entity"
            />
          </span>
        </label>
        <button
          type="button"
          className="secondary-button"
          onClick={() => {
            setDraftFilters(filters);
            setFilterDialogOpen(true);
          }}
        >
          <Filter size={16} /> Filter
        </button>
      </div>
      {error && (
        <div className="alert" role="alert">
          {error}
        </div>
      )}
      <div className="audit-list-heading">
        <div>
          <h2>System events</h2>
          <p>Latest first · Timestamps shown in WIB (UTC+7).</p>
        </div>
      </div>
      <div className="audit-results-card">
        <div className="table-wrap admin-table audit-table">
          <table>
            <thead>
              <tr>
                <th>Record ID</th>
                <th>Actor</th>
                <th>Action</th>
                <th>Entity type</th>
                <th>Entity ID</th>
                <th>Created at ↓</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr>
                  <td colSpan={6} className="user-table-feedback">
                    Loading audit events…
                  </td>
                </tr>
              ) : entries.length === 0 ? (
                <tr>
                  <td colSpan={6} className="user-table-feedback">
                    No audit events match these filters.
                  </td>
                </tr>
              ) : (
                entries.map((item) => (
                  <tr key={item.id}>
                    <td>
                      <strong>AL-{String(item.id).padStart(4, "0")}</strong>
                    </td>
                    <td>{item.actorName || item.actorUsername || "System"}</td>
                    <td>{formatAction(item.action)}</td>
                    <td>{item.entityType || "—"}</td>
                    <td>{item.entityId || "—"}</td>
                    <td>{formatDate(item.createdAt)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <div className="user-pagination audit-pagination">
          <span>
            Showing {first}–{last} of {result.totalElements} events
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
              onClick={() => {
                setLoading(true);
                setError("");
                setPage((value) => value - 1);
              }}
            >
              ‹
            </button>
            <span className="user-current-page">{page + 1}</span>
            <button
              className="secondary-button"
              aria-label="Next page"
              disabled={loading || page + 1 >= totalPages}
              onClick={() => {
                setLoading(true);
                setError("");
                setPage((value) => value + 1);
              }}
            >
              ›
            </button>
          </div>
        </div>
      </div>
      {filterDialogOpen && (
        <div
          className="modal-backdrop audit-filter-backdrop"
          role="presentation"
          onMouseDown={(event) =>
            event.target === event.currentTarget && setFilterDialogOpen(false)
          }
        >
          <section
            className="modal audit-filter-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="audit-filter-title"
          >
            <div className="audit-filter-dialog-heading">
              <div>
                <h2 id="audit-filter-title">Filter Audit Logs</h2>
                <p>
                  Narrow the read-only event list by action and event details.
                </p>
              </div>
              <button
                className="icon-button"
                aria-label="Close filters"
                onClick={() => setFilterDialogOpen(false)}
              >
                <X size={18} />
              </button>
            </div>
            <div className="audit-filter-dialog-fields">
              <label>
                Action
                <select
                  value={draftFilters.action}
                  onChange={(event) =>
                    updateDraft("action", event.target.value)
                  }
                >
                  <option value="">All actions</option>
                  {actions.map(([value, label]) => (
                    <option key={value} value={value}>
                      {label}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Entity type
                <select
                  value={draftFilters.entityType}
                  onChange={(event) =>
                    updateDraft("entityType", event.target.value)
                  }
                >
                  <option value="">All entities</option>
                  {entityTypes.map((value) => (
                    <option key={value} value={value}>
                      {value.replaceAll("_", " ")}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Actor
                <select
                  value={draftFilters.actorId}
                  onChange={(event) =>
                    updateDraft("actorId", event.target.value)
                  }
                >
                  <option value="">All actors</option>
                  {actors.map((actor) => (
                    <option key={actor.id} value={actor.id}>
                      {actor.fullName || actor.username}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Date range
                <select
                  value={draftFilters.dateRange}
                  onChange={(event) =>
                    updateDraft("dateRange", event.target.value)
                  }
                >
                  <option value="">Any date</option>
                  <option value="today">Today</option>
                  <option value="7days">Last 7 days</option>
                  <option value="30days">Last 30 days</option>
                </select>
              </label>
            </div>
            <div className="audit-filter-dialog-actions">
              <button
                type="button"
                className="secondary-button"
                onClick={() => setFilterDialogOpen(false)}
              >
                Cancel
              </button>
              <button
                type="button"
                className="primary-button"
                onClick={() => {
                  setLoading(true);
                  setError("");
                  setPage(0);
                  setFilters((current) => ({ ...current, ...draftFilters }));
                  setFilterDialogOpen(false);
                }}
              >
                Apply Filters
              </button>
            </div>
          </section>
        </div>
      )}
    </section>
  );
}
