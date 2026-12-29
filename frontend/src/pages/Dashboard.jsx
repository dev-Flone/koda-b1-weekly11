import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  ArrowRight,
  CircleCheck,
  CirclePlay,
  Clock3,
  History,
  Inbox,
  Layers3,
  Network,
  Ticket,
  UsersRound,
} from "lucide-react";
import { useAuth } from "../auth/AuthContext";
import api from "../services/api";

const valueOf = (counts, key) => counts?.[key] || 0;
const listOf = (data) => data?.items || data?.content || data || [];
const formatAuditAction = (action) =>
  (action || "-").toLowerCase().replaceAll("_", " ").replace(/\b\w/g, (letter) => letter.toUpperCase());

export default function Dashboard() {
  const [summary, setSummary] = useState(null);
  const [tickets, setTickets] = useState([]);
  const [approvals, setApprovals] = useState([]);
  const [adminData, setAdminData] = useState({
    users: null,
    teams: null,
    categories: null,
    audit: null,
  });
  const [error, setError] = useState("");
  const navigate = useNavigate();
  const { user } = useAuth();
  const roles = user?.roles || [];
  const isAdmin = roles.includes("ADMIN");
  const isRequester = roles.includes("REQUESTER");
  const isAgent = roles.includes("AGENT");
  const isSupervisor = roles.includes("SUPERVISOR");
  const displayName = (user?.fullName || user?.username || "there").split(
    " ",
  )[0];

  useEffect(() => {
    let active = true;
    async function load() {
      if (isAdmin) {
        const results = await Promise.allSettled([
          api.get("/users", { params: { page: 0, size: 1 } }),
          api.get("/support-teams"),
          api.get("/categories"),
          api.get("/audit-logs", { params: { page: 0, size: 5 } }),
        ]);
        if (active)
          setAdminData({
            users:
              results[0].status === "fulfilled"
                ? (results[0].value.data.totalElements ?? 0)
                : null,
            teams:
              results[1].status === "fulfilled"
                ? listOf(results[1].value.data)
                : null,
            categories:
              results[2].status === "fulfilled"
                ? listOf(results[2].value.data)
                : null,
            audit:
              results[3].status === "fulfilled"
                ? listOf(results[3].value.data)
                : null,
          });
        if (active && results.every((result) => result.status === "rejected"))
          setError("Could not load administration data");
        return;
      }

      const [summaryRes, ticketsRes] = await Promise.allSettled([
        api.get("/tickets/summary"),
        api.get("/tickets", { params: { page: 0, size: 6 } }),
      ]);
      if (!active) return;
      if (summaryRes.status === "fulfilled") setSummary(summaryRes.value.data);
      if (ticketsRes.status === "fulfilled")
        setTickets(listOf(ticketsRes.value.data));
      if (summaryRes.status === "rejected" && ticketsRes.status === "rejected")
        setError("Could not load dashboard data");

      if (isSupervisor) {
        const result = await api
          .get("/approvals", {
            params: { status: "PENDING", page: 0, size: 4 },
          })
          .catch(() => null);
        if (active && result)
          setApprovals(result.data.content || result.data.items || []);
      }
    }
    load();
    return () => {
      active = false;
    };
  }, [isSupervisor, isAdmin]);

  const counts = summary?.counts || {};
  const statusValue = (key) => (summary ? valueOf(counts, key) : "--");
  const cards = isRequester
    ? [
        ["Total My Tickets", summary?.total ?? "—", Ticket],
        ["Open", statusValue("OPEN"), Inbox],
        ["In Progress", statusValue("IN_PROGRESS"), CirclePlay],
        ["Resolved", statusValue("RESOLVED"), CircleCheck],
      ]
    : isAgent
      ? [
          ["My Assigned Tickets", summary?.total ?? "--", Ticket],
          ["Open", statusValue("OPEN"), Inbox],
          ["In Progress", statusValue("IN_PROGRESS"), CirclePlay],
          ["Resolved", statusValue("RESOLVED"), CircleCheck],
        ]
      : [
          [
            "Team Open Tickets",
            summary
              ? valueOf(counts, "OPEN") + valueOf(counts, "IN_PROGRESS")
              : "--",
            Ticket,
          ],
          ["Unassigned", summary?.unassigned ?? "--", Inbox],
          ["Pending Approvals", summary?.pendingApprovals ?? "--", Clock3],
          ["In Progress", statusValue("IN_PROGRESS"), CirclePlay],
        ];

  if (isAdmin)
    return (
      <AdminDashboard
        data={adminData}
        error={error}
        navigate={navigate}
        displayName={displayName}
      />
    );

  return (
    <div>
      <div className="page-heading dashboard-title desktop-dashboard-heading">
        <div>
          {isAgent || isRequester ? (
            <>
              <h1>Good morning, {displayName}.</h1>
              <p>
                {isAgent
                  ? "See what's assigned to you and pick up where you left off."
                  : "Track your requests and see what needs your attention."}
              </p>
            </>
          ) : (
            <>
              <p className="page-kicker">Supervisor workspace</p>
              <h1>Dashboard</h1>
              <p>
                Monitor tickets, assign work, and review requests for your
                support team.
              </p>
            </>
          )}
        </div>
        <button
          className={
            isSupervisor ? "secondary-button compact" : "primary-button compact"
          }
          onClick={() => navigate(isRequester ? "/tickets/new" : "/tickets")}
        >
          {isRequester
            ? "+ Create Ticket"
            : isAgent
              ? "View Assigned Tickets"
              : "View Team Tickets"}
        </button>
      </div>
      <div className="mobile-dashboard-heading">
        <h1>Dashboard</h1>
        <p>
          Welcome, {user?.fullName || displayName}.{" "}
          {isRequester
            ? "Here's your ticket overview."
            : isAgent
              ? "Here's your assigned work."
              : "Here's your team overview."}
        </p>
        <span className="page-kicker">
          {isRequester ? "Requester" : isAgent ? "Agent" : "Supervisor"}{" "}
          workspace
        </span>
      </div>
      {error && (
        <div className="alert" role="alert">
          {error}
        </div>
      )}
      <section
        className={`summary-grid role-summary-grid ${isRequester ? "requester-role-summary-grid" : ""}`}
      >
        {cards.map(([label, value, Icon]) => (
          <article className="summary-item" key={label}>
            <span className="summary-icon">
              <Icon size={20} strokeWidth={1.9} />
            </span>
            <strong>{String(value).padStart(2, "0")}</strong>
            <span>{label}</span>
          </article>
        ))}
      </section>
      <section className="dashboard-mobile-links">
        <h2>
          {isRequester
            ? "My tickets"
            : isAgent
              ? "Assigned work"
              : "Team actions"}
        </h2>
        <p>
          {isRequester
            ? "Track requests and create a new ticket."
            : isAgent
              ? tickets.length
                ? `Review the ${tickets[0].title || "latest"} ticket assigned to you.`
                : "Review tickets assigned to you."
              : approvals.length === 1
                ? "One request is awaiting an approval decision."
                : approvals.length > 1
                  ? `${approvals.length} requests are awaiting approval decisions.`
                  : "Review team tickets and approval requests."}
        </p>
        <button
          className="primary-button"
          onClick={() =>
            navigate(
              isRequester
                ? "/tickets/new"
                : isSupervisor
                  ? "/approvals"
                  : "/tickets",
            )
          }
        >
          {isRequester
            ? "Create Ticket"
            : isAgent
              ? "My Assigned Tickets"
              : "Approval Requests"}
        </button>
        {(isRequester || isSupervisor) && (
          <button
            className="secondary-button"
            onClick={() => navigate(isSupervisor ? "/reports" : "/tickets")}
          >
            {isRequester ? "View My Tickets" : "Reports"}
          </button>
        )}
      </section>
      {isSupervisor && approvals.length > 0 && (
        <section className="dashboard-section">
          <div className="section-heading">
            <div>
              <h2>Approval Queue</h2>
              <p>Requests that need a decision in your team.</p>
            </div>
            <button
              className="text-button"
              onClick={() => navigate("/approvals")}
            >
              View all approvals →
            </button>
          </div>
          <div className="approval-queue">
            {approvals.slice(0, 3).map((item) => (
              <article key={item.id}>
                <div>
                  <a onClick={() => navigate(`/tickets/${item.ticketId}`)}>
                    {item.ticketNumber}
                  </a>
                  <strong>{item.ticketTitle}</strong>
                  <small>
                    {item.requestedByName} · {item.categoryName || "Request"}{" "}
                    ·{" "}
                    {item.requestedAt
                      ? new Date(item.requestedAt).toLocaleString()
                      : ""}
                  </small>
                </div>
                <StatusBadge value={item.status || "PENDING"} />
                <button
                  className="primary-button compact"
                  onClick={() => navigate("/approvals")}
                >
                  Review Approval
                </button>
              </article>
            ))}
          </div>
        </section>
      )}
      <section className="table-section dashboard-ticket-section">
        <div className="section-heading">
          <div>
            <h2>
              {isRequester
                ? "Recent My Tickets"
                : isAgent
                  ? "Assigned ticket queue"
                  : "Team Ticket Queue"}
            </h2>
            <p>
              {isRequester
                ? "Updates on tickets you submitted."
                : isAgent
                  ? "Only tickets assigned to your account."
                  : "Recent tickets in your support team."}
            </p>
          </div>
          <button className="text-button" onClick={() => navigate("/tickets")}>
            View all
          </button>
        </div>
        {tickets.length === 0 ? (
          <div className="empty-state">No tickets to display.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Ticket</th>
                  <th>Title</th>
                  <th>Category</th>
                  <th>Priority</th>
                  <th>Ticket Status</th>
                  <th>Approval Status</th>
                  {isSupervisor && <th>Assignee</th>}
                </tr>
              </thead>
              <tbody>
                {tickets.slice(0, 5).map((ticket) => (
                  <tr
                    key={ticket.id}
                    onClick={() => navigate(`/tickets/${ticket.id}`)}
                  >
                    <td>
                      <a>{ticket.ticketNumber}</a>
                    </td>
                    <td>{ticket.title}</td>
                    <td>{ticket.categoryName || "-"}</td>
                    <td>
                      <StatusBadge value={ticket.priority} />
                    </td>
                    <td>
                      <StatusBadge value={ticket.status} />
                    </td>
                    <td>
                      <StatusBadge
                        value={
                          ticket.approvalStatus ||
                          (ticket.requiresApproval === false
                            ? "NOT_REQUIRED"
                            : "UNKNOWN")
                        }
                      />
                    </td>
                    {isSupervisor && (
                      <td>{ticket.assigneeName || "Unassigned"}</td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
      <div className="dashboard-context-grid">
        <article>
          <h2>
            {isRequester
              ? "Resolution to review"
              : isAgent
                ? "Queue context"
                : "Your team"}
          </h2>
          <p>
            {isRequester
              ? "Confirm a resolution or reopen a request if more help is needed."
              : isAgent
                ? "Your dashboard shows the latest assigned work and its current lifecycle."
                : "Tickets needing assignment and approval are listed at the top of this workspace."}
          </p>
          <button
            className="text-button"
            onClick={() =>
              navigate(
                isRequester ? "/tickets" : isAgent ? "/tickets" : "/approvals",
              )
            }
          >
            {isRequester
              ? "Review my tickets"
              : isAgent
                ? "Open assigned queue"
                : "Review approvals"}{" "}
            →
          </button>
        </article>
        <article>
          <h2>
            {isRequester
              ? "Need a hand?"
              : isAgent
                ? "Your scope"
                : "Team workload"}
          </h2>
          <p>
            {isRequester
              ? "Start a request for hardware, access, or other internal support."
              : isAgent
                ? "You only see tickets assigned to your account. Internal notes stay with the support team."
                : "Review open work and assign an available team member."}
          </p>
          <button
            className="text-button"
            onClick={() => navigate(isRequester ? "/tickets/new" : "/tickets")}
          >
            {isRequester ? "Create a ticket" : "View team tickets"} →
          </button>
        </article>
      </div>
    </div>
  );
}

function AdminDashboard({ data, error, navigate, displayName }) {
  const cards = [
    ["Total Users", data.users ?? "--", UsersRound],
    [
      "Active Support Teams",
      data.teams ? data.teams.filter((team) => team.active).length : "--",
      Network,
    ],
    [
      "Active Categories",
      data.categories
        ? data.categories.filter((category) => category.active !== false).length
        : "--",
      Layers3,
    ],
    ["Recent Audit Events", data.audit ? data.audit.length : "--", History],
  ];
  return (
    <div>
      <div className="page-heading admin-desktop-heading">
        <div>
          <p className="page-kicker">Administrator workspace</p>
          <h1>System Overview</h1>
          <p>Monitor daily activity and manage KodaDesk administration.</p>
        </div>
      </div>
      <div className="mobile-dashboard-heading admin-mobile-heading">
        <h1>Dashboard</h1>
        <p>Welcome, {displayName}. Here's your system overview.</p>
        <span className="page-kicker">Administrator workspace</span>
      </div>
      {error && (
        <div className="alert" role="alert">
          {error}
        </div>
      )}
      <section className="summary-grid role-summary-grid admin-role-summary-grid">
        {cards.map(([label, value, Icon]) => (
          <article className="summary-item" key={label}>
            <span className="summary-icon">
              <Icon size={20} strokeWidth={1.9} />
            </span>
            <strong>{String(value).padStart(2, "0")}</strong>
            <span>
              {label === "Active Support Teams" ? (
                <>
                  <span className="desktop-metric-label">
                    Active Support Teams
                  </span>
                  <span className="mobile-metric-label">Active Teams</span>
                </>
              ) : (
                label
              )}
            </span>
          </article>
        ))}
      </section>
      <section className="admin-shortcuts">
        <div className="section-heading">
          <div>
            <h2>Administration shortcuts</h2>
            <p>Manage common resources and access.</p>
          </div>
        </div>
        <div>
          {[
            ["Manage Users", "Accounts and roles", "/admin/users", UsersRound],
            [
              "Manage Teams",
              "Team access and members",
              "/admin/teams",
              Network,
            ],
            [
              "Manage Categories",
              "Routing and approvals",
              "/admin/categories",
              Layers3,
            ],
          ].map(([title, text, path, Icon]) => (
            <button key={path} onClick={() => navigate(path)}>
              <span className="admin-shortcut-icon">
                <Icon size={20} strokeWidth={1.9} />
              </span>
              <span>
                <strong>{title}</strong>
                <small>{text}</small>
              </span>
              <ArrowRight size={17} aria-hidden="true" />
            </button>
          ))}
        </div>
      </section>
      <section className="admin-mobile-links">
        <h2>Administration</h2>
        <p>Manage routing and review system activity.</p>
        <button
          className="primary-button"
          onClick={() => navigate("/admin/categories")}
        >
          Categories
        </button>
        <button
          className="secondary-button"
          onClick={() => navigate("/reports")}
        >
          Reports
        </button>
      </section>
      <section className="table-section admin-audit-section">
        <div className="section-heading">
          <div>
            <h2>Recent audit activity</h2>
            <p>System events from the current authorized scope.</p>
          </div>
          <button
            className="secondary-button"
            onClick={() => navigate("/admin/audit")}
          >
            View Audit Logs
          </button>
        </div>
        {data.audit === null ? (
          <div className="empty-state">Loading audit activity...</div>
        ) : data.audit.length ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Record ID</th>
                  <th>Actor</th>
                  <th>Action</th>
                  <th>Entity Type</th>
                  <th>Entity ID</th>
                  <th>Created at</th>
                </tr>
              </thead>
              <tbody>
                {data.audit.slice(0, 4).map((event, index) => (
                  <tr key={event.id || index}>
                    <td>
                      <strong>
                        AL-{String(event.id || "").padStart(4, "0")}
                      </strong>
                    </td>
                    <td>
                      {event.actorName ||
                        event.actorUsername ||
                        event.actor ||
                        "-"}
                    </td>
                    <td>{formatAuditAction(event.action)}</td>
                    <td>{event.entityType || "-"}</td>
                    <td>{event.entityId || "-"}</td>
                    <td>
                      {event.createdAt
                        ? `${new Intl.DateTimeFormat("en-GB", {
                            day: "2-digit",
                            month: "short",
                            year: "numeric",
                            hour: "2-digit",
                            minute: "2-digit",
                            hourCycle: "h23",
                            timeZone: "Asia/Jakarta",
                          }).format(new Date(event.createdAt))} WIB`
                        : "-"}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="empty-state">No recent audit events.</div>
        )}
      </section>
    </div>
  );
}

export function StatusBadge({ value }) {
  const normalized = String(value || "UNKNOWN")
    .toUpperCase()
    .replaceAll(" ", "_");
  return (
    <span className={`status-badge status-${normalized.toLowerCase()}`}>
      {normalized.replaceAll("_", " ")}
    </span>
  );
}
