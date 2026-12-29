import { useEffect, useState } from "react";
import { Download } from "lucide-react";
import api from "../services/api";
import { StatusBadge } from "./Dashboard";

const blank = {
  search: "",
  status: "",
  ticketStatus: "",
  ticketType: "",
  priority: "",
  categoryId: "",
  supportTeamId: "",
  assigneeId: "",
  from: "",
  to: "",
};
const rowsOf = (data) => data?.items || data?.content || data || [];
const wibBoundary = (date, end = false) =>
  date ? `${date}T${end ? "23:59:59" : "00:00:00"}+07:00` : "";
const formatWibDate = (value) => {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "—";
  const parts = new Intl.DateTimeFormat("en-GB", {
    day: "2-digit",
    month: "short",
    hour: "2-digit",
    minute: "2-digit",
    timeZone: "Asia/Jakarta",
  }).formatToParts(date);
  const part = (type) => parts.find((item) => item.type === type)?.value || "";
  return `${part("day")} ${part("month")} · ${part("hour")}:${part("minute")}`;
};

function ReportBadge({ value, label }) {
  const normalized = String(value || "UNKNOWN")
    .toUpperCase()
    .replaceAll(" ", "_");
  const text =
    label ||
    normalized
      .replaceAll("_", " ")
      .toLowerCase()
      .replace(/\b\w/g, (letter) => letter.toUpperCase());
  return <span className={`status-badge status-${normalized.toLowerCase()}`}>{text}</span>;
}

export default function Reports() {
  const [kind, setKind] = useState("tickets");
  const [draft, setDraft] = useState(blank);
  const [filters, setFilters] = useState(blank);
  const [preview, setPreview] = useState([]);
  const [categories, setCategories] = useState([]);
  const [teams, setTeams] = useState([]);
  const [busy, setBusy] = useState(false);
  const [exportNotice, setExportNotice] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    Promise.allSettled([
      api.get("/categories"),
      api.get("/support-teams"),
    ]).then(([categoryResult, teamResult]) => {
      if (categoryResult.status === "fulfilled")
        setCategories(rowsOf(categoryResult.value.data));
      if (teamResult.status === "fulfilled")
        setTeams(rowsOf(teamResult.value.data));
    });
  }, []);

  useEffect(() => {
    let active = true;
    const params =
      kind === "tickets"
        ? Object.fromEntries(
            Object.entries({
              search: filters.search,
              categoryId: filters.categoryId,
              ticketType: filters.ticketType,
              priority: filters.priority,
              status: filters.status,
              supportTeamId: filters.supportTeamId,
              assigneeId: filters.assigneeId,
              createdFrom: wibBoundary(filters.from),
              createdTo: wibBoundary(filters.to, true),
            }).filter(([, value]) => value),
          )
        : Object.fromEntries(
            Object.entries({
              search: filters.search,
              status: filters.status,
              categoryId: filters.categoryId,
              ticketStatus: filters.ticketStatus,
              priority: filters.priority,
              supportTeamId: filters.supportTeamId,
              requestedFrom: wibBoundary(filters.from),
              requestedTo: wibBoundary(filters.to, true),
            }).filter(([, value]) => value),
          );
    const previewPath =
      kind === "tickets"
        ? "/reports/tickets/preview"
        : "/reports/approvals/preview";
    api
      .get(previewPath, {
        params: { ...params, page: 0, size: 10 },
      })
      .then(({ data }) => {
        if (active) setPreview(rowsOf(data));
      })
      .catch((err) => {
        if (active)
          setError(
            err.response?.data?.message || "Could not load report preview",
          );
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [kind, filters]);

  async function download() {
    setBusy(true);
    setError("");
    setExportNotice({ state: "progress" });
    try {
      const params =
        kind === "tickets"
          ? {
              search: filters.search || undefined,
              categoryId: filters.categoryId || undefined,
              ticketType: filters.ticketType || undefined,
              priority: filters.priority || undefined,
              status: filters.status || undefined,
              supportTeamId: filters.supportTeamId || undefined,
              assigneeId: filters.assigneeId || undefined,
              createdFrom: wibBoundary(filters.from) || undefined,
              createdTo: wibBoundary(filters.to, true) || undefined,
            }
          : {
              search: filters.search || undefined,
              status: filters.status || undefined,
              categoryId: filters.categoryId || undefined,
              ticketStatus: filters.ticketStatus || undefined,
              priority: filters.priority || undefined,
              supportTeamId: filters.supportTeamId || undefined,
              requestedFrom: wibBoundary(filters.from) || undefined,
              requestedTo: wibBoundary(filters.to, true) || undefined,
            };
      const { data, headers } = await api.get(`/reports/${kind}`, {
        params,
        responseType: "blob",
      });
      const filename =
        headers["content-disposition"]?.match(/filename="([^"]+)"/)?.[1] ||
        `${kind}-report.csv`;
      const url = URL.createObjectURL(
        new Blob([data], { type: "text/csv;charset=UTF-8" }),
      );
      const link = document.createElement("a");
      link.href = url;
      link.download = filename;
      link.click();
      URL.revokeObjectURL(url);
      setExportNotice({ state: "ready", filename });
    } catch (err) {
      setExportNotice({
        state: "failed",
        message: err.response?.data?.message || "The download was interrupted. Your filters are unchanged.",
      });
    } finally {
      setBusy(false);
    }
  }

  function apply() {
    setLoading(true);
    setExportNotice(null);
    setFilters({ ...draft });
    setError("");
  }
  function reset() {
    setLoading(true);
    setExportNotice(null);
    setDraft(blank);
    setFilters(blank);
    setError("");
  }

  function updateMobileFilter(field, value) {
    setLoading(true);
    setExportNotice(null);
    const next = { ...draft, [field]: value };
    setDraft(next);
    setFilters(next);
    setError("");
  }

  const dateLabel = kind === "tickets" ? "Created Date" : "Requested Date";
  const statusLabel = kind === "tickets" ? "Ticket Status" : "Approval Status";
  const statusOptions =
    kind === "tickets"
      ? ["OPEN", "IN_PROGRESS", "PENDING", "RESOLVED", "CLOSED", "CANCELLED"]
      : ["PENDING", "APPROVED", "REJECTED"];

  function displayStatus(value) {
    if (!value) return "-";
    if (value === "PENDING" && kind === "approvals") return "Awaiting Approval";
    return value
      .replaceAll("_", " ")
      .toLowerCase()
      .replace(/\b\w/g, (letter) => letter.toUpperCase());
  }

  return (
    <div className="reports-page">
      <div className="page-heading">
        <div>
          <p className="page-kicker">Reporting Workspace</p>
          <h1>Reports</h1>
          <p>Review and export ticket and approval records.</p>
        </div>
        <button
          className="primary-button compact report-desktop-export"
          disabled={busy}
          onClick={download}
        >
          <Download size={15} /> {busy ? "Exporting…" : "Export CSV"}
        </button>
      </div>
      {error && (
        <div className="alert" role="alert">
          {error}
        </div>
      )}
      {exportNotice && (
        <div
          className={`report-export-notice is-${exportNotice.state}`}
          role={exportNotice.state === "failed" ? "alert" : "status"}
        >
          <span className="report-export-mark" aria-hidden="true">
            {exportNotice.state === "failed" ? "!" : exportNotice.state === "ready" ? "✓" : "…"}
          </span>
          <span>
            {exportNotice.state === "progress" && "Exporting…"}
            {exportNotice.state === "ready" && (
              <><strong>CSV ready</strong><span> {exportNotice.filename} has been downloaded.</span></>
            )}
            {exportNotice.state === "failed" && <><strong>Export failed</strong><span> {exportNotice.message}</span></>}
          </span>
          {exportNotice.state === "failed" && (
            <button className="text-button" onClick={download}>Retry export</button>
          )}
        </div>
      )}
      <div className="report-tabs" role="tablist" aria-label="Report type">
        <button
          className={kind === "tickets" ? "active" : ""}
          role="tab"
          aria-selected={kind === "tickets"}
          onClick={() => {
            setLoading(true);
            setExportNotice(null);
            setKind("tickets");
            setDraft(blank);
            setFilters(blank);
          }}
        >
          Ticket Report
        </button>
        <button
          className={kind === "approvals" ? "active" : ""}
          role="tab"
          aria-selected={kind === "approvals"}
          onClick={() => {
            setLoading(true);
            setExportNotice(null);
            setKind("approvals");
            setDraft(blank);
            setFilters(blank);
          }}
        >
          Approval Report
        </button>
      </div>
      <div className="report-scope" role="region" aria-label="Active report scope">
        <div className="report-scope-summary">
          <span className="report-scope-icon" aria-hidden="true">✓</span>
          <strong className="report-scope-desktop-title">Report scope</strong>
          <span className="report-scope-desktop-copy">
            {kind === "tickets"
              ? "Tickets visible to your account and authorized teams"
              : "Approval records visible to your account and authorized teams"}
          </span>
          <small className="report-scope-time">WIB (UTC+7)</small>
          <span className="report-scope-kicker">ACTIVE SCOPE</span>
          <strong className="report-scope-mobile-title">Authorized scope</strong>
        </div>
        <div className="report-mobile-controls">
          <label>
            {dateLabel}
            <span className="report-date-range">
              <input
                aria-label={`${dateLabel} from`}
                type="date"
                value={draft.from}
                onChange={(event) => updateMobileFilter("from", event.target.value)}
              />
              <span aria-hidden="true">–</span>
              <input
                aria-label={`${dateLabel} to`}
                type="date"
                value={draft.to}
                onChange={(event) => updateMobileFilter("to", event.target.value)}
              />
            </span>
          </label>
          <label>
            {statusLabel}
            <select
              aria-label={statusLabel}
              value={draft.status}
              onChange={(event) => updateMobileFilter("status", event.target.value)}
            >
              <option value="">All statuses</option>
              {statusOptions.map((value) => (
                <option key={value} value={value}>{displayStatus(value)}</option>
              ))}
            </select>
          </label>
        </div>
      </div>
      <button
        className="primary-button report-mobile-export"
        disabled={busy}
        onClick={download}
      >
        <Download size={16} /> {busy ? "Exporting…" : "Export CSV"}
      </button>
      <p className="report-mobile-export-note">
        Exports include all records matching your current filters.
      </p>
      <section className="report-filters">
        <h2>Filters</h2>
        <div className="report-filter-grid">
          {kind === "tickets" ? (
            <>
              <label>
                Ticket status
                <select
                  value={draft.status}
                  onChange={(event) =>
                    setDraft({ ...draft, status: event.target.value })
                  }
                >
                  <option value="">All statuses</option>
                  {[
                    "OPEN",
                    "IN_PROGRESS",
                    "PENDING",
                    "RESOLVED",
                    "CLOSED",
                    "CANCELLED",
                  ].map((value) => (
                    <option key={value} value={value}>
                      {value.replaceAll("_", " ")}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Ticket type
                <select
                  value={draft.ticketType}
                  onChange={(event) =>
                    setDraft({ ...draft, ticketType: event.target.value })
                  }
                >
                  <option value="">All types</option>
                  <option value="INCIDENT">Incident</option>
                  <option value="SERVICE_REQUEST">Service request</option>
                </select>
              </label>
              <label>
                Priority
                <select
                  value={draft.priority}
                  onChange={(event) =>
                    setDraft({ ...draft, priority: event.target.value })
                  }
                >
                  <option value="">All priorities</option>
                  {["LOW", "MEDIUM", "HIGH", "CRITICAL"].map((value) => (
                    <option key={value}>{value}</option>
                  ))}
                </select>
              </label>
              <label>
                Category
                <select
                  value={draft.categoryId}
                  onChange={(event) =>
                    setDraft({ ...draft, categoryId: event.target.value })
                  }
                >
                  <option value="">All categories</option>
                  {categories.map((category) => (
                    <option key={category.id} value={category.id}>
                      {category.name}
                    </option>
                  ))}
                </select>
              </label>
            </>
          ) : (
            <>
              <label>
                Approval status
                <select
                  value={draft.status}
                  onChange={(event) =>
                    setDraft({ ...draft, status: event.target.value })
                  }
                >
                  <option value="">All statuses</option>
                  <option value="PENDING">Awaiting approval</option>
                  <option value="APPROVED">Approved</option>
                  <option value="REJECTED">Rejected</option>
                </select>
              </label>
              <label>
                Category
                <select
                  value={draft.categoryId}
                  onChange={(event) =>
                    setDraft({ ...draft, categoryId: event.target.value })
                  }
                >
                  <option value="">All categories</option>
                  {categories.map((category) => (
                    <option key={category.id} value={category.id}>
                      {category.name}
                    </option>
                  ))}
                </select>
              </label>
            </>
          )}
          <label>
            Support team
            <select
              value={draft.supportTeamId}
              onChange={(event) =>
                setDraft({ ...draft, supportTeamId: event.target.value })
              }
            >
              <option value="">All teams</option>
              {teams.map((team) => (
                <option key={team.id} value={team.id}>
                  {team.name}
                </option>
              ))}
            </select>
          </label>
          {kind === "tickets" && (
            <label>
              Assignee ID
              <input
                type="number"
                min="1"
                value={draft.assigneeId}
                onChange={(event) =>
                  setDraft({ ...draft, assigneeId: event.target.value })
                }
                placeholder="All assignees"
              />
            </label>
          )}
          <label>
            {kind === "tickets"
              ? "Created date · From"
              : "Requested date · From"}
            <input
              type="date"
              value={draft.from}
              onChange={(event) =>
                setDraft({ ...draft, from: event.target.value })
              }
            />
          </label>
          <label>
            {kind === "tickets" ? "Created date · To" : "Requested date · To"}
            <input
              type="date"
              value={draft.to}
              onChange={(event) =>
                setDraft({ ...draft, to: event.target.value })
              }
            />
          </label>
          <label className="report-search-label">
            Search
            <input
              value={draft.search}
              onChange={(event) =>
                setDraft({ ...draft, search: event.target.value })
              }
              placeholder="Ticket number, title, requester"
            />
          </label>
        </div>
        <div className="report-filter-actions">
          <button className="text-button" onClick={reset}>
            Reset
          </button>
          <button className="secondary-button" onClick={apply}>
            Apply Filters
          </button>
        </div>
      </section>
      <section className="report-preview">
        <div className="section-heading">
          <div>
            <h2>
              <span className="report-preview-desktop-title">Report preview</span>
              <span className="report-preview-mobile-title">Preview</span>
            </h2>
            <p>Exports include records matching your current filters.</p>
          </div>
          <small>{preview.length} matching records shown</small>
        </div>
        {loading ? (
          <div className="loading-state">Loading report preview...</div>
        ) : (
          <div className="table-wrap report-table">
            <table>
              <thead>
                {kind === "tickets" ? (
                  <tr>
                    <th>Ticket</th>
                    <th>Title</th>
                    <th>Category</th>
                    <th>Priority</th>
                    <th>Ticket Status</th>
                    <th>Team</th>
                    <th>Assignee</th>
                    <th>Created</th>
                    <th>Resolved</th>
                    <th>Closed</th>
                  </tr>
                ) : (
                  <tr>
                    <th>Ticket</th>
                    <th>Requester</th>
                    <th>Approval Status</th>
                    <th>Requested</th>
                    <th>Decided by</th>
                    <th>Decision date</th>
                    <th>Rejection reason</th>
                  </tr>
                )}
              </thead>
              <tbody>
                {preview.map((row) =>
                  kind === "tickets" ? (
                    <tr key={row.id ?? row.ticketNumber}>
                      <td>{row.ticketNumber}</td>
                      <td>{row.title}</td>
                      <td>{row.categoryName || "-"}</td>
                      <td>
                        <StatusBadge value={row.priority} />
                      </td>
                      <td>
                        <StatusBadge value={row.status} />
                      </td>
                      <td>{row.supportTeamName || "-"}</td>
                      <td>{row.assigneeName || "Unassigned"}</td>
                      <td>{formatWibDate(row.createdAt)}</td>
                      <td>{formatWibDate(row.resolvedAt)}</td>
                      <td>{formatWibDate(row.closedAt)}</td>
                    </tr>
                  ) : (
                    <tr key={row.id ?? row.approvalId}>
                      <td>{row.ticketNumber}</td>
                      <td>{row.requestedByName || row.requesterName}</td>
                      <td>
                        <StatusBadge value={row.status || row.approvalStatus} />
                      </td>
                      <td>{formatWibDate(row.requestedAt)}</td>
                      <td>{row.decidedByName || "—"}</td>
                      <td>{formatWibDate(row.decidedAt)}</td>
                      <td>{row.rejectionReason || "—"}</td>
                    </tr>
                  ),
                )}
                {preview.length === 0 && (
                  <tr>
                    <td colSpan={kind === "tickets" ? 10 : 7}>
                      No records match the current filters.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        )}
        {!loading && (
          <div className="report-mobile-cards" aria-label="Report preview records">
            {preview.map((row) => (
              <article
                className="report-mobile-record"
                key={row.id ?? row.approvalId ?? row.ticketNumber}
              >
                <div className="report-mobile-record-meta">
                  <strong>{row.ticketNumber || "Ticket"}</strong>
                  <span>
                    {kind === "tickets"
                      ? row.categoryName || "Uncategorized"
                      : row.supportTeamName || "Approval request"}
                  </span>
                </div>
                <h3>
                  {kind === "tickets" ? row.title : row.ticketTitle || "Approval request"}
                </h3>
                <div className="report-mobile-badges">
                  {kind === "tickets" ? (
                    <>
                      <ReportBadge value={row.status} />
                      <ReportBadge
                        value={
                          row.approvalStatus ||
                          (row.requiresApproval === false ? "NOT_REQUIRED" : "UNKNOWN")
                        }
                        label={row.approvalStatus === "PENDING" ? "Awaiting Approval" : undefined}
                      />
                    </>
                  ) : (
                    <>
                      {row.ticketStatus && <ReportBadge value={row.ticketStatus} />}
                      <ReportBadge
                        value={row.status || row.approvalStatus}
                        label={
                          (row.status || row.approvalStatus) === "PENDING"
                            ? "Awaiting Approval"
                            : undefined
                        }
                      />
                    </>
                  )}
                </div>
                <p>
                  {kind === "tickets"
                    ? displayStatus(row.priority)
                    : row.requestedByName || row.requesterName || "Requester unavailable"}
                  <span aria-hidden="true"> · </span>
                  {kind === "tickets" ? row.assigneeName || "Unassigned" : row.decidedByName || "Awaiting decision"}
                </p>
              </article>
            ))}
            {preview.length === 0 && (
              <p className="report-mobile-empty">No records match the current filters.</p>
            )}
          </div>
        )}
        <div className="pagination">
          <span>Showing {preview.length} records</span>
          <span>Rows: 10</span>
        </div>
      </section>
    </div>
  );
}
