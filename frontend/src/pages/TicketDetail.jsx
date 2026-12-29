import { useEffect, useState } from "react";
import { useLocation, useNavigate, useParams } from "react-router-dom";
import api from "../services/api";
import { useAuth } from "../auth/AuthContext";
import { StatusBadge } from "./Dashboard";

export default function TicketDetail() {
  const { id } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const { user } = useAuth();
  const roles = user?.roles || [];
  const isSupervisor = roles.includes("SUPERVISOR");
  const isAgent = roles.includes("AGENT");
  const isRequester = roles.includes("REQUESTER");
  const [ticket, setTicket] = useState(null);
  const [histories, setHistories] = useState([]);
  const [comments, setComments] = useState([]);
  const [attachments, setAttachments] = useState([]);
  const [agents, setAgents] = useState([]);
  const [assigneeId, setAssigneeId] = useState("");
  const [commentText, setCommentText] = useState("");
  const [commentFiles, setCommentFiles] = useState([]);
  const [pendingCommentId, setPendingCommentId] = useState(null);
  const [internalNote, setInternalNote] = useState(false);
  const [workflowAction, setWorkflowAction] = useState("");
  const [workflowText, setWorkflowText] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [commentBusy, setCommentBusy] = useState(false);
  const [ticketAttachmentBusy, setTicketAttachmentBusy] = useState(false);
  const [message, setMessage] = useState("");

  async function load() {
    const [ticketRes, historyRes, commentRes, attachmentRes] =
      await Promise.all([
        api.get(`/tickets/${id}`),
        api.get(`/tickets/${id}/histories`),
        api.get(`/tickets/${id}/comments`),
        api.get(`/tickets/${id}/attachments`),
      ]);
    setTicket(ticketRes.data);
    setHistories(historyRes.data || []);
    setComments(commentRes.data || []);
    setAttachments(attachmentRes.data || []);
    if (isSupervisor && ticketRes.data.status === "OPEN")
      api
        .get(`/tickets/${id}/assignable-agents`)
        .then(({ data }) => setAgents(data || []))
        .catch(() => {});
  }

  useEffect(() => {
    load().catch((err) =>
      setError(err.response?.data?.message || "Could not load ticket"),
    );
  }, [id, isSupervisor]);

  async function runQuickAction(action) {
    setBusy(true);
    setError("");
    setMessage("");
    try {
      await api.post(`/tickets/${id}/${action}`);
      await load();
      setMessage("Ticket updated successfully.");
    } catch (err) {
      if (err.response?.status === 409) {
        try {
          await load();
          setError(
            "This ticket changed while you were viewing it. The latest state is loaded.",
          );
        } catch {
          setError(
            "This ticket changed. Refresh the page to load its latest state.",
          );
        }
      } else setError(err.response?.data?.message || "Could not update ticket");
    } finally {
      setBusy(false);
    }
  }

  async function submitWorkflow(event) {
    event.preventDefault();
    if (!workflowText.trim()) return;
    setBusy(true);
    setError("");
    try {
      const body =
        workflowAction === "resolve"
          ? { resolutionSummary: workflowText.trim() }
          : { reason: workflowText.trim() };
      await api.post(`/tickets/${id}/${workflowAction}`, body);
      setWorkflowAction("");
      setWorkflowText("");
      await load();
      setMessage("Ticket updated successfully.");
    } catch (err) {
      if (err.response?.status === 409) {
        try {
          await load();
          setError(
            "This ticket changed while you were viewing it. The latest state is loaded.",
          );
        } catch {
          setError(
            "This ticket changed. Refresh the page to load its latest state.",
          );
        }
      } else setError(err.response?.data?.message || "Could not update ticket");
    } finally {
      setBusy(false);
    }
  }

  async function assignTicket(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      await api.post(`/tickets/${id}/assign`, {
        assigneeId: Number(assigneeId),
        version: ticket.version,
      });
      await load();
      setMessage("Ticket assigned successfully.");
    } catch (err) {
      if (err.response?.status === 409) {
        try {
          await load();
          setError(
            "This ticket changed while you were assigning it. The latest state is loaded.",
          );
        } catch {
          setError(
            "This ticket changed. Refresh the page to load its latest state.",
          );
        }
      } else setError(err.response?.data?.message || "Could not assign ticket");
    } finally {
      setBusy(false);
    }
  }

  async function sendComment(event) {
    event.preventDefault();
    if (!pendingCommentId && !commentText.trim()) return;
    setCommentBusy(true);
    setError("");
    let replyWasCreated = Boolean(pendingCommentId);
    try {
      let commentId = pendingCommentId;
      if (!commentId) {
        const { data } = await api.post(`/tickets/${id}/comments`, {
          content: commentText.trim(),
          internal: internalNote,
        });
        commentId = data.id;
        replyWasCreated = true;
        setComments((current) => [...current, data]);
        setPendingCommentId(commentId);
        setCommentText("");
      }

      const remainingFiles = commentFiles.filter((entry) => !entry.uploaded);
      for (const entry of remainingFiles) {
        const body = new FormData();
        body.append("file", entry.file);
        const { data } = await api.post(
          `/tickets/${id}/comments/${commentId}/attachments`,
          body,
          { headers: { "Content-Type": "multipart/form-data" } },
        );
        setAttachments((current) => [...current, data]);
        setCommentFiles((current) =>
          current.map((item) =>
            item.key === entry.key ? { ...item, uploaded: true } : item,
          ),
        );
      }
      setCommentFiles([]);
      setPendingCommentId(null);
      setMessage(remainingFiles.length ? "Reply and attachments sent." : "Reply sent.");
    } catch (err) {
      setError(
        replyWasCreated
          ? `Reply is saved. ${err.response?.data?.message || "An attachment could not be uploaded. Retry to send the remaining file(s)."}`
          : err.response?.data?.message || "Reply could not be sent",
      );
    } finally {
      setCommentBusy(false);
    }
  }

  function selectCommentAttachments(event) {
    const incoming = Array.from(event.target.files || []);
    const valid = incoming.filter(
      (file) => file.size <= 5 * 1024 * 1024 && /\.(jpe?g|png|pdf)$/i.test(file.name),
    );
    if (valid.length !== incoming.length) {
      setError("Choose JPG, JPEG, PNG, or PDF files up to 5 MB each.");
    } else {
      setError("");
    }
    setCommentFiles((current) => [
      ...current,
      ...valid.map((file) => ({
        key: `${Date.now()}-${Math.random()}`,
        file,
        uploaded: false,
      })),
    ].slice(0, 5));
    event.target.value = "";
  }

  async function uploadTicketAttachment(event) {
    const file = event.target.files?.[0];
    if (!file) return;
    if (file.size > 5 * 1024 * 1024 || !/\.(jpe?g|png|pdf)$/i.test(file.name)) {
      setError("Choose a JPG, JPEG, PNG, or PDF file up to 5 MB.");
      event.target.value = "";
      return;
    }
    setTicketAttachmentBusy(true);
    setError("");
    try {
      const body = new FormData();
      body.append("file", file);
      const { data } = await api.post(`/tickets/${id}/attachments`, body, {
        headers: { "Content-Type": "multipart/form-data" },
      });
      setAttachments((current) => [...current, data]);
      setMessage("Ticket attachment uploaded.");
    } catch (err) {
      setError(err.response?.data?.message || "Attachment could not be uploaded");
    } finally {
      setTicketAttachmentBusy(false);
      event.target.value = "";
    }
  }

  async function downloadAttachment(attachment) {
    try {
      const { data } = await api.get(`/attachments/${attachment.id}/download`, {
        responseType: "blob",
      });
      const url = URL.createObjectURL(data);
      const link = document.createElement("a");
      link.href = url;
      link.download = attachment.originalFilename;
      link.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      setError(
        err.response?.data?.message || "Attachment could not be downloaded",
      );
    }
  }

  if (error && !ticket)
    return (
      <div className="alert" role="alert">
        {error}
      </div>
    );
  if (!ticket) return <div className="loading-state">Loading ticket...</div>;

  return (
    <div>
      <button className="back-link" onClick={() => navigate("/tickets")}>
        ←{" "}
        {isRequester
          ? "My Tickets"
          : isAgent
            ? "My Assigned Tickets"
            : "Team Tickets"}
      </button>
      <div className="ticket-detail-heading">
        <div>
          <h1>
            {ticket.ticketNumber} <span>/</span> {ticket.title}
          </h1>
          <div className="ticket-detail-statuses">
            <span>Ticket Status</span>
            <StatusBadge value={ticket.status} />
            <span>Approval Status</span>
            <StatusBadge
              value={
                ticket.approvalStatus ||
                (ticket.requiresApproval === false ? "NOT_REQUIRED" : "UNKNOWN")
              }
            />
            <StatusBadge value={ticket.priority} />
          </div>
        </div>
        <div className="heading-actions">
          {isAgent && ticket.status === "OPEN" && (
            <button
              className="primary-button"
              disabled={busy}
              onClick={() => runQuickAction("start")}
            >
              Start Working
            </button>
          )}
          {isAgent && ticket.status === "IN_PROGRESS" && (
            <>
              <button
                className="secondary-button"
                disabled={busy}
                onClick={() => {
                  setWorkflowAction("hold");
                  setWorkflowText("");
                }}
              >
                Hold
              </button>
              <button
                className="primary-button"
                disabled={busy}
                onClick={() => {
                  setWorkflowAction("resolve");
                  setWorkflowText("");
                }}
              >
                Resolve
              </button>
            </>
          )}
          {isAgent && ticket.status === "PENDING" && (
            <button
              className="primary-button"
              disabled={busy}
              onClick={() => runQuickAction("continue")}
            >
              Continue Working
            </button>
          )}
          {isSupervisor && ["OPEN", "IN_PROGRESS"].includes(ticket.status) && (
            <button
              className="secondary-button"
              disabled={busy}
              onClick={() => {
                setWorkflowAction("cancel");
                setWorkflowText("");
              }}
            >
              Cancel Ticket
            </button>
          )}
          {isRequester && ticket.status === "OPEN" && (
            <button
              className="danger-button"
              disabled={busy}
              onClick={() => {
                setWorkflowAction("cancel");
                setWorkflowText("");
              }}
            >
              Cancel Ticket
            </button>
          )}
          {isRequester && ticket.status === "RESOLVED" && (
            <>
              <button
                className="secondary-button"
                disabled={busy}
                onClick={() => runQuickAction("reopen")}
              >
                Reopen Ticket
              </button>
              <button
                className="primary-button"
                disabled={busy}
                onClick={() => runQuickAction("confirm")}
              >
                Confirm Resolution
              </button>
            </>
          )}
        </div>
      </div>
      {location.state?.notice && <div className="alert" role="status">{location.state.notice}</div>}
      {error && (
        <div className="alert" role="alert">
          {error}
        </div>
      )}
      {message && (
        <div className="success-message" role="status">
          {message}
        </div>
      )}
      <div className="detail-grid ticket-detail-grid">
        <div className="detail-column">
          <section className="detail-main ticket-description">
            <h2>Description</h2>
            <p>{ticket.description}</p>
            {attachments.length > 0 && (
              <div className="attachment-list">
                {attachments.map((attachment) => (
                  <button
                    key={attachment.id}
                    onClick={() => downloadAttachment(attachment)}
                  >
                    <span>
                      <strong>{attachment.originalFilename}</strong>
                      <small>
                        {Math.max(1, Math.round(attachment.size / 1024))} KB
                      </small>
                    </span>
                    <span aria-hidden="true">↓</span>
                  </button>
                ))}
              </div>
            )}
            <label className="secondary-button attach-control">
              <span>{ticketAttachmentBusy ? "Uploading..." : "Add ticket attachment"}</span>
              <input
                type="file"
                accept=".jpg,.jpeg,.png,.pdf"
                onChange={uploadTicketAttachment}
                disabled={ticketAttachmentBusy}
              />
            </label>
          </section>
          <section className="detail-main conversation-card">
            <h2>Conversation</h2>
            {comments.length ? (
              <div className="comment-list">
                {comments.map((comment) => (
                  <article
                    key={comment.id}
                    className={comment.internal ? "internal-comment" : ""}
                  >
                    <div>
                      <strong>{comment.authorName}</strong>
                      {comment.internal && <span>Internal note</span>}
                      <time>
                        {comment.createdAt
                          ? new Date(comment.createdAt).toLocaleString()
                          : ""}
                      </time>
                    </div>
                    <p>{comment.content}</p>
                  </article>
                ))}
              </div>
            ) : (
              <p className="muted">No public replies yet.</p>
            )}
            <form className="reply-form" onSubmit={sendComment}>
              {(isAgent || isSupervisor) && (
                <div className="reply-tabs">
                  <button
                    type="button"
                    className={!internalNote ? "selected" : ""}
                    onClick={() => setInternalNote(false)}
                  >
                    Public Reply
                  </button>
                  <button
                    type="button"
                    className={internalNote ? "selected" : ""}
                    onClick={() => setInternalNote(true)}
                  >
                    Internal Note
                  </button>
                </div>
              )}
              <label className="sr-only" htmlFor="ticket-reply">
                Reply
              </label>
              <textarea
                id="ticket-reply"
                value={commentText}
                onChange={(event) => setCommentText(event.target.value)}
                disabled={Boolean(pendingCommentId)}
                placeholder={
                  internalNote
                    ? "Write an internal note..."
                    : "Write a public reply..."
                }
                maxLength={10000}
              />
              <div className="reply-actions">
                <label className="secondary-button attach-control">
                  <span>{pendingCommentId ? "Add remaining files" : "Attach File"}</span>
                  <input
                    type="file"
                    accept=".jpg,.jpeg,.png,.pdf"
                    onChange={selectCommentAttachments}
                    disabled={Boolean(pendingCommentId)}
                  />
                </label>
                <button
                  className="primary-button"
                  disabled={commentBusy || (!commentText.trim() && !pendingCommentId)}
                >
                  {commentBusy ? "Sending..." : pendingCommentId ? "Retry Attachments" : "Send Reply"}
                </button>
              </div>
              {commentFiles.length > 0 && (
                <ul className="selected-attachment-list">
                  {commentFiles.map((entry) => (
                    <li key={entry.key}>
                      <span>{entry.file.name}</span>
                      <small>{entry.uploaded ? "Uploaded" : "Ready to send"}</small>
                    </li>
                  ))}
                </ul>
              )}
            </form>
          </section>
          <section className="detail-main activity-card">
            <h2>Activity</h2>
            {histories.length ? (
              <div className="activity-list">
                {histories.map((item) => (
                  <article key={item.id}>
                    <span>{item.action}</span>
                    <small>
                      {item.details ||
                        (item.statusFrom || item.statusTo
                          ? `${item.statusFrom || ""} → ${item.statusTo || ""}`
                          : "Activity recorded")}
                    </small>
                    <time>
                      {item.createdAt
                        ? new Date(item.createdAt).toLocaleTimeString([], {
                            hour: "2-digit",
                            minute: "2-digit",
                          })
                        : ""}
                    </time>
                  </article>
                ))}
              </div>
            ) : (
              <p className="muted">No activity recorded.</p>
            )}
          </section>
        </div>
        <aside className="detail-column detail-sidebar">
          <section className="detail-meta">
            <h2>Ticket Information</h2>
            <dl>
              <dt>Requester</dt>
              <dd>{ticket.requesterName}</dd>
              <dt>Category</dt>
              <dd>{ticket.categoryName}</dd>
              <dt>Ticket Type</dt>
              <dd>{String(ticket.ticketType || "").replaceAll("_", " ")}</dd>
              <dt>Support Team</dt>
              <dd>{ticket.supportTeamName || "-"}</dd>
              <dt>Assigned Agent</dt>
              <dd>{ticket.assigneeName || "Unassigned"}</dd>
              <dt>Created</dt>
              <dd>
                {ticket.createdAt
                  ? new Date(ticket.createdAt).toLocaleString()
                  : "-"}
              </dd>
              <dt>Last Updated</dt>
              <dd>
                {ticket.updatedAt
                  ? new Date(ticket.updatedAt).toLocaleString()
                  : "-"}
              </dd>
            </dl>
          </section>
          <section className="detail-meta">
            <h2>Approval</h2>
            <StatusBadge
              value={
                ticket.approvalStatus ||
                (ticket.requiresApproval === false ? "NOT_REQUIRED" : "UNKNOWN")
              }
            />
            <p>
              {ticket.approvalStatus === "APPROVED"
                ? "The request was approved."
                : ticket.approvalStatus === "PENDING"
                  ? "Waiting for supervisor review."
                  : ticket.approvalStatus === "REJECTED"
                    ? "The request was rejected."
                    : ticket.requiresApproval === false
                      ? "No approval is required."
                      : "Approval status is not included in the current ticket response."}
            </p>
          </section>
          {isSupervisor && ticket.status === "OPEN" && (
            <section className="detail-meta">
              <h2>{ticket.assigneeName ? "Reassign Agent" : "Assign Agent"}</h2>
              <form className="assignment-form" onSubmit={assignTicket}>
                <label htmlFor="ticket-assignee">Team agent</label>
                <select
                  id="ticket-assignee"
                  value={assigneeId}
                  onChange={(event) => setAssigneeId(event.target.value)}
                  required
                >
                  <option value="">Choose an agent</option>
                  {agents.map((agent) => (
                    <option key={agent.id} value={agent.id}>
                      {agent.fullName} ({agent.username})
                    </option>
                  ))}
                </select>
                <button
                  className="primary-button"
                  disabled={busy || !assigneeId || agents.length === 0}
                >
                  {busy
                    ? "Assigning..."
                    : ticket.assigneeName
                      ? "Reassign Agent"
                      : "Assign Agent"}
                </button>
              </form>
            </section>
          )}
        </aside>
      </div>
      {workflowAction && (
        <div
          className="modal-backdrop"
          role="presentation"
          onMouseDown={(event) =>
            event.target === event.currentTarget &&
            !busy &&
            setWorkflowAction("")
          }
        >
          <section
            className="modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="workflow-modal-title"
          >
            <div className="modal-heading">
              <h2 id="workflow-modal-title">
                {
                  {
                    hold: "Put ticket on hold",
                    resolve: "Resolve ticket",
                    cancel: "Cancel ticket",
                  }[workflowAction]
                }
              </h2>
              <button
                className="text-button"
                disabled={busy}
                onClick={() => setWorkflowAction("")}
              >
                Close
              </button>
            </div>
            <form className="form-stack" onSubmit={submitWorkflow}>
              <label>
                {
                  {
                    hold: "Reason for hold",
                    resolve: "Resolution summary",
                    cancel: "Cancellation reason",
                  }[workflowAction]
                }
                <textarea
                  value={workflowText}
                  onChange={(event) => setWorkflowText(event.target.value)}
                  maxLength={workflowAction === "resolve" ? 5000 : 2000}
                  required
                />
              </label>
              <button
                className="primary-button"
                disabled={busy || !workflowText.trim()}
              >
                {busy
                  ? "Updating..."
                  : {
                      hold: "Put on Hold",
                      resolve: "Resolve Ticket",
                      cancel: "Cancel Ticket",
                    }[workflowAction]}
              </button>
            </form>
          </section>
        </div>
      )}
    </div>
  );
}
