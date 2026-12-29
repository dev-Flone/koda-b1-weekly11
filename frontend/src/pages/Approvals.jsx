import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import api from "../services/api";
import { useAuth } from "../auth/AuthContext";
import { StatusBadge } from "./Dashboard";

const tabs = [
  ["PENDING", "Pending"],
  ["APPROVED", "Approved"],
  ["REJECTED", "Rejected"],
  ["", "All"],
];

export default function Approvals() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [items, setItems] = useState([]);
  const [item, setItem] = useState(null);
  const [status, setStatus] = useState("PENDING");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [dialog, setDialog] = useState("");
  const [rejectionReason, setRejectionReason] = useState("");
  const { user } = useAuth();
  const canDecide = user?.roles?.includes("SUPERVISOR");

  useEffect(() => {
    let active = true;
    const request = id
      ? api.get(`/approvals/${id}`)
      : api.get("/approvals", {
          params: { status: status || undefined, page: 0, size: 50 },
        });
    request
      .then(({ data }) => {
        if (!active) return;
        if (id) setItem(data);
        else setItems(data.content || data.items || []);
        setError("");
      })
      .catch((err) => {
        if (active)
          setError(
            err.response?.data?.detail ||
              err.response?.data?.message ||
              "Could not load approval requests",
          );
      });
    return () => {
      active = false;
    };
  }, [id, status]);

  async function decide(approved) {
    if (!item) return;
    setBusy(true);
    setError("");
    try {
      const { data } = await api.post(
        `/approvals/${item.id}/${approved ? "approve" : "reject"}`,
        {
          version: item.version,
          rejectionReason: approved ? undefined : rejectionReason.trim(),
        },
      );
      setItem(data);
      setDialog("");
      setRejectionReason("");
    } catch (err) {
      if (err.response?.status === 409) {
        const conflictMessage =
          err.response?.data?.detail ||
          err.response?.data?.message ||
          "This request changed while it was being reviewed.";
        try {
          const { data } = await api.get(`/approvals/${item.id}`);
          setItem(data);
          setDialog("");
          setRejectionReason("");
          setError(conflictMessage);
        } catch {
          setError(`${conflictMessage} Refresh to load the latest state.`);
        }
      } else {
        setError(
          err.response?.data?.detail ||
            err.response?.data?.message ||
            "Decision could not be saved",
        );
      }
    } finally {
      setBusy(false);
    }
  }

  if (id)
    return (
      <div>
        <button className="back-link" onClick={() => navigate("/approvals")}>
          ← Approval Requests
        </button>
        {error && (
          <div className="alert" role="alert">
            {error}
          </div>
        )}
        {!item ? (
          <div className="loading-state">Loading approval...</div>
        ) : (
          <>
            <div className="page-heading approval-detail-heading">
              <div>
                <p className="page-kicker">
                  Approval request / {item.ticketNumber}
                </p>
                <h1>{item.ticketTitle}</h1>
                <p>Review the request and its approval history.</p>
              </div>
              {canDecide && item.status === "PENDING" && (
                <div className="heading-actions">
                  <button
                    className="secondary-button"
                    onClick={() => setDialog("reject")}
                  >
                    Reject
                  </button>
                  <button
                    className="primary-button"
                    onClick={() => setDialog("approve")}
                  >
                    Approve
                  </button>
                </div>
              )}
            </div>
            <div className="approval-detail-grid">
              <div>
                <section className="detail-main">
                  <h2>Request Description</h2>
                  <p>
                    Review ticket <strong>{item.ticketNumber}</strong> and its
                    details before recording your decision.
                  </p>
                  <button
                    className="text-button"
                    onClick={() => navigate(`/tickets/${item.ticketId}`)}
                  >
                    Open ticket details →
                  </button>
                </section>
                <section className="detail-main approval-history">
                  <h2>Activity</h2>
                  <p>Ticket and approval events visible to your team.</p>
                  <div className="approval-event">
                    <span>Approval requested · {item.requestedByName}</span>
                    <time>
                      {item.requestedAt
                        ? new Date(item.requestedAt).toLocaleString()
                        : "-"}
                    </time>
                  </div>
                  {item.decidedAt && (
                    <div className="approval-event">
                      <span>
                        Approval {item.status.toLowerCase()} ·{" "}
                        {item.decidedByName}
                      </span>
                      <time>{new Date(item.decidedAt).toLocaleString()}</time>
                    </div>
                  )}
                </section>
              </div>
              <aside>
                <section className="detail-meta">
                  <h2>Ticket Information</h2>
                  <dl>
                    <dt>Requester</dt>
                    <dd>{item.requestedByName}</dd>
                    <dt>Ticket</dt>
                    <dd>{item.ticketNumber}</dd>
                    <dt>Created at</dt>
                    <dd>
                      {item.requestedAt
                        ? new Date(item.requestedAt).toLocaleString()
                        : "-"}
                    </dd>
                    <dt>Decision</dt>
                    <dd>
                      <StatusBadge value={item.status} />
                    </dd>
                  </dl>
                </section>
                <section className="detail-meta">
                  <h2>Approval</h2>
                  <StatusBadge value={item.status} />
                  {item.rejectionReason && (
                    <p className="rejection-summary">{item.rejectionReason}</p>
                  )}
                  {item.decidedByName && (
                    <p>
                      Decided by {item.decidedByName} ·{" "}
                      {item.decidedAt
                        ? new Date(item.decidedAt).toLocaleString()
                        : ""}
                    </p>
                  )}
                </section>
              </aside>
            </div>
            {dialog && (
              <div
                className="modal-backdrop"
                role="presentation"
                onMouseDown={(event) =>
                  event.target === event.currentTarget && !busy && setDialog("")
                }
              >
                <section
                  className="modal"
                  role="dialog"
                  aria-modal="true"
                  aria-labelledby="approval-confirm-title"
                >
                  <div className="modal-heading">
                    <h2 id="approval-confirm-title">
                      {dialog === "approve"
                        ? "Approve this request?"
                        : "Reject this request?"}
                    </h2>
                    <button
                      className="text-button"
                      onClick={() => setDialog("")}
                    >
                      Close
                    </button>
                  </div>
                  <p>
                    {item.ticketNumber} · {item.ticketTitle}
                  </p>
                  {dialog === "reject" && (
                    <label className="rejection-field">
                      Reason for rejection
                      <textarea
                        value={rejectionReason}
                        onChange={(event) =>
                          setRejectionReason(event.target.value)
                        }
                        maxLength={2000}
                        required
                        autoFocus
                      />
                    </label>
                  )}
                  {error && <div className="alert">{error}</div>}
                  <div className="modal-actions">
                    <button
                      className="secondary-button"
                      disabled={busy}
                      onClick={() => setDialog("")}
                    >
                      Cancel
                    </button>
                    <button
                      className="primary-button"
                      disabled={
                        busy || (dialog === "reject" && !rejectionReason.trim())
                      }
                      onClick={() => decide(dialog === "approve")}
                    >
                      {busy
                        ? "Saving..."
                        : dialog === "approve"
                          ? "Confirm Approval"
                          : "Confirm Rejection"}
                    </button>
                  </div>
                </section>
              </div>
            )}
          </>
        )}
      </div>
    );

  return (
    <div>
      <div className="page-heading">
        <div>
          <p className="page-kicker">IT Support / Approval Queue</p>
          <h1>Approval Requests</h1>
          <p>
            Review requests in your support team. Ticket and approval statuses
            are shown separately.
          </p>
        </div>
      </div>
      {error && (
        <div className="alert" role="alert">
          {error}
        </div>
      )}
      <section className="ticket-filter-panel approval-filter-panel">
        <div
          className="ticket-tabs"
          role="tablist"
          aria-label="Approval status"
        >
          {tabs.map(([value, label]) => (
            <button
              key={label}
              role="tab"
              aria-selected={status === value}
              className={status === value ? "selected" : ""}
              onClick={() => setStatus(value)}
            >
              {label}
            </button>
          ))}
        </div>
      </section>
      <section className="table-section approval-results">
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Ticket</th>
                <th>Requester</th>
                <th>Approval Status</th>
                <th>Requested at</th>
                <th>Decision</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {items.map((row) => (
                <tr key={row.id}>
                  <td>
                    <a onClick={() => navigate(`/approvals/${row.id}`)}>
                      {row.ticketNumber}
                    </a>
                    <small>{row.ticketTitle}</small>
                  </td>
                  <td>{row.requestedByName}</td>
                  <td>
                    <StatusBadge value={row.status} />
                  </td>
                  <td>
                    {row.requestedAt
                      ? new Date(row.requestedAt).toLocaleString()
                      : "-"}
                  </td>
                  <td>{row.decidedByName || "—"}</td>
                  <td>
                    <button
                      className="text-button"
                      onClick={() => navigate(`/approvals/${row.id}`)}
                    >
                      Review →
                    </button>
                  </td>
                </tr>
              ))}
              {items.length === 0 && (
                <tr>
                  <td colSpan="6">No requests in this view.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
        <div className="approval-cards-mobile">
          {items.map((row) => (
            <button
              key={row.id}
              className="approval-mobile-card"
              onClick={() => navigate(`/approvals/${row.id}`)}
            >
              <span>
                <strong>{row.ticketNumber}</strong>
                <small>{row.requestedByName}</small>
              </span>
              <small>{row.ticketTitle}</small>
              <span className="ticket-mobile-badges">
                <StatusBadge value={row.status} />
              </span>
              <small>
                {row.requestedAt
                  ? new Date(row.requestedAt).toLocaleString()
                  : "-"}
              </small>
            </button>
          ))}
        </div>
      </section>
    </div>
  );
}
