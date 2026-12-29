import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Search, SlidersHorizontal } from "lucide-react";
import api from "../services/api";
import { useAuth } from "../auth/AuthContext";
import { StatusBadge } from "./Dashboard";

const emptyFilters = { search: "", status: "", priority: "", categoryId: "" };

export default function Tickets() {
  const [tickets, setTickets] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showFilters, setShowFilters] = useState(false);
  const [error, setError] = useState("");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [filters, setFilters] = useState(emptyFilters);
  const [draftFilters, setDraftFilters] = useState(emptyFilters);
  const [searchInput, setSearchInput] = useState("");
  const navigate = useNavigate();
  const { user } = useAuth();
  const isRequester = user?.roles?.includes("REQUESTER");
  const isAgent = user?.roles?.includes("AGENT");
  const isSupervisor = user?.roles?.includes("SUPERVISOR");
  const activeFilterCount = [filters.priority, filters.categoryId].filter(
    Boolean,
  ).length;
  const tabs = isRequester
    ? ["All", "Open", "In Progress", "Resolved", "Closed", "Cancelled"]
    : isAgent
      ? ["All", "Open", "In Progress", "On Hold", "Resolved", "Closed"]
      : ["All", "Open", "In Progress", "Resolved", "Closed", "Cancelled"];

  async function load(activeFilters, activePage) {
    setLoading(true);
    setError("");
    try {
      const params = Object.fromEntries(
        Object.entries(activeFilters).filter(([, value]) => value !== ""),
      );
      const [ticketsRes, categoriesRes] = await Promise.all([
        api.get("/tickets", {
          params: { ...params, page: activePage, size: 10 },
        }),
        api.get("/categories"),
      ]);
      setTickets(ticketsRes.data.items || ticketsRes.data.content || []);
      setTotalPages(ticketsRes.data.totalPages || 0);
      setCategories(
        categoriesRes.data.content ||
          categoriesRes.data.items ||
          categoriesRes.data ||
          [],
      );
    } catch (err) {
      setError(err.response?.data?.message || "Could not load tickets");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load(filters, page);
  }, [filters, page]);

  function submitSearch(event) {
    event.preventDefault();
    setPage(0);
    setFilters({ ...filters, search: searchInput.trim() });
  }

  function selectTab(tab) {
    const status =
      tab === "All"
        ? ""
        : tab === "On Hold"
          ? "PENDING"
          : tab.toUpperCase().replaceAll(" ", "_");
    setPage(0);
    setFilters({ ...filters, status });
    setDraftFilters({ ...draftFilters, status });
  }

  function applyFilters() {
    setPage(0);
    setFilters({ ...draftFilters, search: filters.search });
    setShowFilters(false);
  }

  return (
    <div>
      <div className="page-heading">
        <div>
          <h1>
            {isRequester
              ? "My Tickets"
              : isAgent
                ? "My Assigned Tickets"
                : "Team Tickets"}
          </h1>
          <p>
            {isRequester
              ? "Find and track requests you have submitted."
              : isAgent
                ? "Review and manage the requests assigned to you."
                : "Review ticket status and assign eligible members of your support team."}
          </p>
        </div>
        {isRequester && (
          <button
            className="primary-button compact"
            onClick={() => navigate("/tickets/new")}
          >
            ＋ Create Ticket
          </button>
        )}
      </div>
      {error && (
        <div className="alert" role="alert">
          {error}
        </div>
      )}
      <section className="ticket-filter-panel">
        <div className="ticket-tabs" role="tablist" aria-label="Ticket status">
          {tabs
            .filter((tab) => !isAgent || tab !== "Cancelled")
            .map((tab) => {
              const value =
                tab === "All"
                  ? ""
                  : tab === "On Hold"
                    ? "PENDING"
                    : tab.toUpperCase().replaceAll(" ", "_");
              return (
                <button
                  key={tab}
                  role="tab"
                  aria-selected={(filters.status || "") === value}
                  className={(filters.status || "") === value ? "selected" : ""}
                  onClick={() => selectTab(tab)}
                >
                  {tab}
                </button>
              );
            })}
        </div>
        <div className="ticket-toolbar">
          <form className="ticket-search" onSubmit={submitSearch}>
            <label className="sr-only" htmlFor="ticket-search">
              Search tickets
            </label>
            <div>
              <Search size={17} />
              <input
                id="ticket-search"
                value={searchInput}
                onChange={(event) => setSearchInput(event.target.value)}
                placeholder="Search by ticket number or title"
              />
              <button className="secondary-button">Search</button>
            </div>
          </form>
          <button
            className="secondary-button"
            onClick={() => {
              setDraftFilters(filters);
              setShowFilters(true);
            }}
          >
            <SlidersHorizontal size={16} /> Filters
            {activeFilterCount ? ` · ${activeFilterCount}` : ""}
          </button>
        </div>
      </section>
      {loading ? (
        <div className="loading-state">Loading tickets...</div>
      ) : tickets.length === 0 ? (
        <div className="empty-state">No tickets match these filters.</div>
      ) : (
        <section className="table-section ticket-results">
          <div className="section-heading">
            <div>
              <h2>
                {isRequester
                  ? "All your tickets"
                  : isAgent
                    ? "Your assigned tickets"
                    : "Team ticket queue"}
              </h2>
              <p>
                {isRequester
                  ? "Updates on tickets you submitted."
                  : isAgent
                    ? "Only tickets assigned to your account."
                    : "Tickets currently in your support team."}
              </p>
            </div>
          </div>
          <div className="table-wrap ticket-table">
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
                  <th>{isSupervisor ? "Created at" : "Updated (WIB)"}</th>
                </tr>
              </thead>
              <tbody>
                {tickets.map((ticket) => (
                  <tr
                    key={ticket.id}
                    onClick={() => navigate(`/tickets/${ticket.id}`)}
                  >
                    <td>
                      <a
                        onClick={(event) => {
                          event.stopPropagation();
                          navigate(`/tickets/${ticket.id}`);
                        }}
                      >
                        {ticket.ticketNumber}
                      </a>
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
                    <td>
                      {ticket.updatedAt
                        ? new Date(ticket.updatedAt).toLocaleTimeString([], {
                            hour: "2-digit",
                            minute: "2-digit",
                          })
                        : "-"}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="ticket-cards-mobile">
            {tickets.map((ticket) => (
              <button
                className="ticket-mobile-card"
                key={ticket.id}
                onClick={() => navigate(`/tickets/${ticket.id}`)}
              >
                <span className="ticket-mobile-meta">
                  <strong>{ticket.ticketNumber}</strong>
                  <span>{ticket.categoryName || "-"}</span>
                </span>
                <strong className="ticket-mobile-title">{ticket.title}</strong>
                <span className="ticket-mobile-badges">
                  <StatusBadge value={ticket.status} />
                  <StatusBadge
                    value={
                      ticket.approvalStatus ||
                      (ticket.requiresApproval === false
                        ? "NOT_REQUIRED"
                        : "UNKNOWN")
                    }
                  />
                </span>
                <small>
                  {ticket.priority} priority ·{" "}
                  {ticket.assigneeName || "Unassigned"}
                </small>
              </button>
            ))}
          </div>
          <div className="pagination">
            <span>
              Showing{" "}
              {tickets.length
                ? `${page * 10 + 1}–${page * 10 + tickets.length}`
                : "0"}{" "}
              tickets
            </span>
            <div>
              <button
                className="secondary-button"
                disabled={page === 0}
                onClick={() => setPage(page - 1)}
              >
                ‹
              </button>
              <span>{page + 1}</span>
              <button
                className="secondary-button"
                disabled={page + 1 >= totalPages}
                onClick={() => setPage(page + 1)}
              >
                ›
              </button>
            </div>
          </div>
        </section>
      )}

      {showFilters && (
        <div
          className="modal-backdrop"
          role="presentation"
          onMouseDown={(event) =>
            event.target === event.currentTarget && setShowFilters(false)
          }
        >
          <div
            className="modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="ticket-filter-title"
          >
            <div className="modal-heading">
              <h2 id="ticket-filter-title">Filter tickets</h2>
              <button
                className="text-button"
                onClick={() => setShowFilters(false)}
              >
                Close
              </button>
            </div>
            <div className="form-stack">
              <label>
                Status
                <select
                  value={draftFilters.status}
                  onChange={(event) =>
                    setDraftFilters({
                      ...draftFilters,
                      status: event.target.value,
                    })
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
                Priority
                <select
                  value={draftFilters.priority}
                  onChange={(event) =>
                    setDraftFilters({
                      ...draftFilters,
                      priority: event.target.value,
                    })
                  }
                >
                  <option value="">All priorities</option>
                  {["LOW", "MEDIUM", "HIGH", "CRITICAL"].map((value) => (
                    <option key={value} value={value}>
                      {value}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Category
                <select
                  value={draftFilters.categoryId}
                  onChange={(event) =>
                    setDraftFilters({
                      ...draftFilters,
                      categoryId: event.target.value,
                    })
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
              <div className="modal-actions">
                <button
                  className="text-button"
                  onClick={() => {
                    setDraftFilters(emptyFilters);
                    setFilters({ ...emptyFilters, search: filters.search });
                    setPage(0);
                    setShowFilters(false);
                  }}
                >
                  Reset
                </button>
                <button className="primary-button" onClick={applyFilters}>
                  Apply Filters
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
