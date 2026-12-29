import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Bell } from "lucide-react";
import { useAuth } from "../auth/AuthContext";
import api from "../services/api";

export default function Notifications() {
  const [data, setData] = useState({ content: [] });
  const [count, setCount] = useState(0);
  const [error, setError] = useState("");
  const [view, setView] = useState("all");
  const [page, setPage] = useState(0);
  const navigate = useNavigate();
  const { user } = useAuth();
  const roles = user?.roles || [];
  const canViewTickets =
    !roles.includes("ADMIN") &&
    roles.some((role) => ["REQUESTER", "AGENT", "SUPERVISOR"].includes(role));

  function formatNotificationDate(value) {
    if (!value) return "";
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return "";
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

  const load = useCallback(async () => {
    try {
      const [pageRes, countRes] = await Promise.all([
        api.get("/notifications", { params: { page, size: 20 } }),
        api.get("/notifications/unread-count"),
      ]);
      setData(pageRes.data);
      setCount(countRes.data?.unreadCount || 0);
    } catch (err) {
      setError(err.response?.data?.message || "Could not load notifications");
    }
  }, [page]);
  useEffect(() => {
    load();
  }, [load]);

  async function markRead(id) {
    try {
      const { data: updated } = await api.patch(`/notifications/${id}/read`);
      setData((current) => ({
        ...current,
        content: (current.content || []).map((item) =>
          item.id === id ? updated : item,
        ),
      }));
      setCount((current) => Math.max(0, current - 1));
    } catch (err) {
      setError(
        err.response?.data?.message || "Notification could not be updated",
      );
    }
  }
  async function markAll() {
    try {
      await api.post("/notifications/read-all");
      setData((current) => ({
        ...current,
        content: (current.content || []).map((item) => ({
          ...item,
          read: true,
        })),
      }));
      setCount(0);
    } catch (err) {
      setError(
        err.response?.data?.message || "Notifications could not be updated",
      );
    }
  }

  return (
    <div>
      <div className="page-heading notification-page-heading">
        <div>
          <h1>Notifications</h1>
          <p>
            <span className="notification-desktop-subtitle">
              Stay up to date on your tickets and approval requests.
            </span>
            <span className="notification-mobile-subtitle">
              Updates on your tickets and approvals.
            </span>
          </p>
        </div>
        {count > 0 && (
          <button className="secondary-button" onClick={markAll}>
            Mark All as Read
          </button>
        )}
      </div>
      {error && <div className="alert">{error}</div>}
      <section className="notification-panel">
        <div
          className="ticket-tabs notification-tabs"
          role="tablist"
          aria-label="Notification view"
        >
          <button
            role="tab"
            aria-selected={view === "all"}
            className={view === "all" ? "selected" : ""}
            onClick={() => setView("all")}
          >
            All
          </button>
          <button
            role="tab"
            aria-selected={view === "unread"}
            className={view === "unread" ? "selected" : ""}
            onClick={() => setView("unread")}
          >
            Unread{count > 0 ? ` (${count})` : ""}
          </button>
        </div>
        <div className="notification-list">
          {(data.content || []).filter((item) => view === "all" || !item.read)
            .length ? (
            (data.content || [])
              .filter((item) => view === "all" || !item.read)
              .map((item) => (
                <article className={item.read ? "" : "unread"} key={item.id}>
                  <span className="notification-icon" aria-hidden="true">
                    <Bell size={18} strokeWidth={1.8} />
                  </span>
                  <div className="notification-copy">
                    <div className="notification-title-row">
                      {item.read && (
                        <span className="notification-read-label">Read</span>
                      )}
                      <strong>{item.title}</strong>
                      {!item.read && (
                        <span className="notification-unread">Unread</span>
                      )}
                    </div>
                    <p>{item.message}</p>
                    <small>{formatNotificationDate(item.createdAt)}</small>
                  </div>
                  <div className="notification-actions">
                    {!item.read && (
                      <button
                        type="button"
                        className="secondary-button notification-mark-read"
                        onClick={() => markRead(item.id)}
                      >
                        Mark as Read
                      </button>
                    )}
                    {item.ticketId && canViewTickets && (
                      <button
                        type="button"
                        className="secondary-button notification-ticket-link"
                        onClick={() => navigate(`/tickets/${item.ticketId}`)}
                      >
                        {item.ticketNumber || "View Ticket"} &rarr;
                      </button>
                    )}
                  </div>
                </article>
              ))
          ) : (
            <div className="empty-state notification-empty-state">
              {view === "unread" ? (
                <div className="notification-empty-copy">
                  <strong>No unread notifications</strong>
                  <span>You are all caught up.</span>
                  <button
                    type="button"
                    className="secondary-button notification-view-all"
                    onClick={() => setView("all")}
                  >
                    View All Notifications
                  </button>
                </div>
              ) : (
                <div className="notification-empty-copy">
                  <strong>No new notifications</strong>
                  <span>New updates will appear here.</span>
                </div>
              )}
            </div>
          )}
        </div>
        {data.totalPages > 1 && (
          <div className="pagination">
            <span>
              Page {page + 1} of {data.totalPages}
            </span>
            <div>
              <button
                className="secondary-button"
                disabled={page === 0}
                onClick={() => setPage((current) => current - 1)}
              >
                ‹
              </button>
              <button
                className="secondary-button"
                disabled={page + 1 >= data.totalPages}
                onClick={() => setPage((current) => current + 1)}
              >
                ›
              </button>
            </div>
          </div>
        )}
      </section>
    </div>
  );
}
