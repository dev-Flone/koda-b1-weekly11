import { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FileUp, X } from "lucide-react";
import api from "../services/api";

const emptyForm = {
  title: "",
  description: "",
  categoryId: "",
  ticketType: "INCIDENT",
  priority: "MEDIUM",
};

export default function CreateTicket() {
  const navigate = useNavigate();
  const fileInput = useRef(null);
  const [categories, setCategories] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [files, setFiles] = useState([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    api
      .get("/categories")
      .then(({ data }) =>
        setCategories(data.content || data.items || data || []),
      )
      .catch((err) =>
        setError(err.response?.data?.message || "Could not load categories"),
      );
  }, []);

  function addFiles(incoming) {
    const accepted = Array.from(incoming).filter(
      (file) =>
        file.size <= 5 * 1024 * 1024 && /\.(jpe?g|png|pdf)$/i.test(file.name),
    );
    if (accepted.length !== incoming.length)
      setError("Choose JPG, JPEG, PNG, or PDF files up to 5 MB each.");
    else setError("");
    setFiles((current) => [...current, ...accepted].slice(0, 5));
  }

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    let createdTicket = null;
    let uploadedCount = 0;
    try {
      const { data: ticket } = await api.post("/tickets", {
        ...form,
        categoryId: Number(form.categoryId),
      });
      createdTicket = ticket;
      for (const file of files) {
        const body = new FormData();
        body.append("file", file);
        await api.post(`/tickets/${ticket.id}/attachments`, body, {
          headers: { "Content-Type": "multipart/form-data" },
        });
        uploadedCount += 1;
      }
      navigate(`/tickets/${ticket.id}`);
    } catch (err) {
      if (createdTicket) {
        const remaining = files.length - uploadedCount;
        navigate(`/tickets/${createdTicket.id}`, {
          replace: true,
          state: {
            notice: `Ticket created successfully, but ${remaining} attachment${remaining === 1 ? "" : "s"} could not be uploaded. Add the missing file${remaining === 1 ? "" : "s"} from this ticket page.`,
          },
        });
        return;
      }
      setError(
        err.response?.data?.message ||
          "Ticket could not be created. Review your details and try again.",
      );
    } finally {
      setBusy(false);
    }
  }

  const selectedCategory = categories.find(
    (category) => String(category.id) === form.categoryId,
  );

  return (
    <div>
      <div className="page-heading">
        <div>
          <h1>Create Ticket</h1>
          <p>
            Tell us what you need so we can route your request to the right
            team.
          </p>
        </div>
      </div>
      {error && (
        <div className="alert" role="alert">
          {error}
        </div>
      )}
      <form className="create-ticket-layout" onSubmit={submit}>
        <section className="create-ticket-card request-details-card">
          <div className="request-fields-panel">
            <h2>Request details</h2>
            <label>
              Title / Subject <span>*</span>
              <input
                value={form.title}
                onChange={(event) =>
                  setForm({ ...form, title: event.target.value })
                }
                placeholder="Summarize what you need"
                maxLength={120}
                required
              />
            </label>
            <div className="form-grid create-ticket-fields">
              <label>
                Ticket Type <span>*</span>
                <select
                  value={form.ticketType}
                  onChange={(event) =>
                    setForm({ ...form, ticketType: event.target.value })
                  }
                >
                  <option value="INCIDENT">Incident</option>
                  <option value="SERVICE_REQUEST">Service request</option>
                </select>
              </label>
              <label>
                Category <span>*</span>
                <select
                  value={form.categoryId}
                  onChange={(event) =>
                    setForm({ ...form, categoryId: event.target.value })
                  }
                  required
                >
                  <option value="">Select category</option>
                  {categories.map((category) => (
                    <option key={category.id} value={category.id}>
                      {category.name}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Priority <span>*</span>
                <select
                  value={form.priority}
                  onChange={(event) =>
                    setForm({ ...form, priority: event.target.value })
                  }
                >
                  <option value="LOW">Low</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="HIGH">High</option>
                  <option value="CRITICAL">Critical</option>
                </select>
              </label>
              <label>
                Support Team
                <select value={selectedCategory?.supportTeamId || ""} disabled>
                  <option>
                    {selectedCategory?.supportTeamName || "Assigned by category"}
                  </option>
                </select>
              </label>
            </div>
            {selectedCategory?.requiresApproval && (
              <p className="approval-hint">
                This request requires supervisor approval before work can begin.
              </p>
            )}
          </div>
        </section>
        <section className="create-ticket-card create-ticket-description">
          <label>
            Description <span>*</span>
            <textarea
              value={form.description}
              onChange={(event) =>
                setForm({ ...form, description: event.target.value })
              }
              placeholder="Describe the issue or request in detail"
              maxLength={2000}
              required
            />
          </label>
          <div className="form-actions">
            <button
              className="secondary-button"
              type="button"
              onClick={() => navigate("/tickets")}
            >
              Cancel
            </button>
            <button className="primary-button" disabled={busy}>
              {busy ? "Submitting..." : "Submit Ticket"}
            </button>
          </div>
        </section>
        <aside className="create-ticket-side">
          <section className="create-ticket-card attachment-card">
            <h2 className="attachment-title-desktop">Attachments</h2>
            <h2 className="attachment-title-mobile"><FileUp size={16} /> Optional attachments</h2>
            <p>Optional. JPG, JPEG, PNG or PDF. Maximum 5 MB per file.</p>
            <input
              ref={fileInput}
              type="file"
              accept=".jpg,.jpeg,.png,.pdf"
              multiple
              hidden
              onChange={(event) => addFiles(event.target.files || [])}
            />
            <div
              className="upload-drop"
              onDragOver={(event) => event.preventDefault()}
              onDrop={(event) => {
                event.preventDefault();
                addFiles(event.dataTransfer.files);
              }}
            >
              <FileUp size={20} />
              <span>Drag and drop files here</span>
              <button
                type="button"
                className="secondary-button"
                onClick={() => fileInput.current?.click()}
              >
                Browse Files
              </button>
            </div>
            {files.length > 0 && (
              <ul className="selected-files">
                {files.map((file, index) => (
                  <li key={`${file.name}-${index}`}>
                    <span>
                      {file.name}
                      <small>
                        {Math.max(1, Math.round(file.size / 1024))} KB
                      </small>
                    </span>
                    <button
                      type="button"
                      aria-label={`Remove ${file.name}`}
                      onClick={() =>
                        setFiles((current) =>
                          current.filter((_, fileIndex) => fileIndex !== index),
                        )
                      }
                    >
                      <X size={16} />
                    </button>
                  </li>
                ))}
              </ul>
            )}
            <div className="what-next">
              <h3>What happens next?</h3>
              <p>
                The support team will receive your ticket. You can follow
                updates in My Tickets and Notifications.
              </p>
            </div>
          </section>
        </aside>
        <button
          className="primary-button create-ticket-mobile-submit"
          disabled={busy}
        >
          {busy ? "Submitting..." : "Submit Ticket"}
        </button>
      </form>
    </div>
  );
}
