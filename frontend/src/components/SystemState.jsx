import { useNavigate } from "react-router-dom";
import { Headset, RefreshCw } from "lucide-react";

const states = {
  denied: {
    code: "403",
    title: "Access Denied",
    description: "You don’t have permission to view this resource.",
    action: "Back to Dashboard",
  },
  missing: {
    code: "404",
    title: "Not Found",
    description: "This resource was not found or is no longer available.",
    action: "Back to Dashboard",
  },
  expired: {
    code: "401",
    title: "Session Expired",
    description: "Sign in again to continue working in KodaDesk.",
    action: "Back to Sign In",
  },
  error: {
    code: "NETWORK ERROR",
    title: "Couldn’t Load Workspace",
    description: "Check your connection and try again.",
    action: "Retry",
  },
  loading: {
    code: "",
    title: "Loading Workspace",
    description: "Retrieving your latest data…",
  },
};

export default function SystemState({ kind = "missing", onRetry }) {
  const navigate = useNavigate();
  const state = states[kind] || states.missing;
  return (
    <main className={`system-state system-${kind}`}>
      <header className="system-brand">
        <span className="brand-mark">
          <Headset size={19} />
        </span>
        <strong>KodaDesk</strong>
      </header>
      <section className="system-state-card">
        {state.code && <span className="system-code">{state.code}</span>}
        {kind === "loading" && (
          <span className="system-loader" aria-hidden="true" />
        )}
        <h1>{state.title}</h1>
        <p>{state.description}</p>
        {kind !== "loading" && (
          <button
            className="primary-button"
            onClick={() =>
              kind === "error"
                ? onRetry?.()
                : navigate(kind === "expired" ? "/login" : "/")
            }
          >
            {kind === "error" && <RefreshCw size={15} />}
            {state.action}
          </button>
        )}
      </section>
    </main>
  );
}
