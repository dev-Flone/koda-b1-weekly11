import { useState } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { Eye, EyeOff, Headset } from "lucide-react";
import { useAuth } from "../auth/AuthContext";

const initialForm = {
  username: "",
  password: "",
  confirmPassword: "",
  fullName: "",
  employeeNumber: "",
  email: "",
};

export default function Login() {
  const { user, login, register, sessionExpired } = useAuth();
  const navigate = useNavigate();
  const [mode, setMode] = useState("login");
  const [form, setForm] = useState(initialForm);
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [error, setError] = useState("");
  const [registrationComplete, setRegistrationComplete] = useState(false);
  const [busy, setBusy] = useState(false);
  const registrationEnabled =
    import.meta.env.VITE_ENABLE_REGISTRATION === "true" ||
    (import.meta.env.DEV &&
      import.meta.env.VITE_ENABLE_REGISTRATION !== "false");

  if (user) return <Navigate to="/" replace />;

  function switchMode(nextMode) {
    setMode(nextMode);
    setRegistrationComplete(false);
    setError("");
  }

  async function submit(event) {
    event.preventDefault();
    setError("");

    if (mode === "register" && form.password !== form.confirmPassword) {
      setError("Passwords do not match. Check both fields and try again.");
      return;
    }

    setBusy(true);
    try {
      if (mode === "login") {
        await login(form.username, form.password);
        navigate("/");
      } else {
        await register({
          username: form.username.trim(),
          fullName: form.fullName.trim(),
          employeeNumber: form.employeeNumber.trim(),
          email: form.email.trim(),
          password: form.password,
        });
        setForm(initialForm);
        setRegistrationComplete(true);
      }
    } catch (err) {
      const response = err.response?.data;
      const validationMessage = Object.values(response?.errors || {}).find(
        (message) => typeof message === "string" && message.trim(),
      );
      setError(
        validationMessage ||
          response?.detail ||
          response?.message ||
          response?.error ||
          (mode === "register"
            ? "Unable to create your account. Check the details and try again."
            : "Unable to sign in. Check your credentials and try again."),
      );
    } finally {
      setBusy(false);
    }
  }

  const isRegister = mode === "register";
  const passwordType = showPassword ? "text" : "password";

  if (registrationComplete) {
    return (
      <main className="login-page registration-complete-page">
        <section className="registration-complete-card" aria-labelledby="registration-complete-title">
          <div className="registration-complete-brand">
            <span className="brand-mark"><Headset size={20} strokeWidth={2.1} /></span>
            <span>KodaDesk</span>
          </div>
          <p className="auth-kicker">Account Created</p>
          <h1 id="registration-complete-title">Registration Complete</h1>
          <p>Your Requester account is ready. Sign in to continue.</p>
          <button className="primary-button" onClick={() => switchMode("login")}>
            Back to Sign In
          </button>
        </section>
      </main>
    );
  }

  return (
    <main className="login-page">
      <aside className="login-aside" data-ui="weekly11-auth-brand">
        <div className="login-brand">
          <span className="brand-mark">
            <Headset size={20} strokeWidth={2.1} />
          </span>
          <span>KodaDesk</span>
          <small className="mobile-auth-caption">Employee Workspace</small>
        </div>
        <div className="login-intro">
          <p className="login-eyebrow">Internal service desk</p>
          <h2>
            Support that
            <br className="desktop-break" /> keeps work moving.
          </h2>
          <p className="login-description">
            Submit requests, follow their progress, and connect with your
            support team in one place.
          </p>
          <span className="login-accent-rule" />
        </div>
        <p className="login-footer">
          KodaDesk <span>/</span> Employee workspace
        </p>
      </aside>

      <section className="login-main">
        <div
          className={`login-panel ${isRegister ? "register-panel" : ""}`}
          data-ui="weekly11-auth-form"
        >
          <p className="auth-kicker">
            {isRegister ? "Development registration" : "Secure sign-in"}
          </p>
          <h1>{isRegister ? "Create an account" : "Sign in to KodaDesk"}</h1>
          <p className="auth-description">
            {isRegister
              ? "Development registration creates a Requester account."
              : "Use your company credentials to access your workspace."}
          </p>

          {sessionExpired && !isRegister && (
            <div className="alert auth-message" role="status">
              <strong>Session Expired</strong>
              <span> Sign in again to continue working in KodaDesk.</span>
            </div>
          )}
          {error && (
            <div className="alert auth-message" role="alert">
              {error}
            </div>
          )}

          <form className="auth-form" onSubmit={submit}>
            {isRegister && (
              <label>
                Full name <span aria-hidden="true">*</span>
                <input
                  autoComplete="name"
                  value={form.fullName}
                  onChange={(event) =>
                    setForm({ ...form, fullName: event.target.value })
                  }
                  placeholder="Enter your full name"
                  maxLength={100}
                  required
                />
              </label>
            )}
            {isRegister && (
              <label>
                Employee number <span aria-hidden="true">*</span>
                <input
                  autoComplete="off"
                  value={form.employeeNumber}
                  onChange={(event) =>
                    setForm({ ...form, employeeNumber: event.target.value })
                  }
                  placeholder="Enter your employee number"
                  maxLength={32}
                  required
                />
              </label>
            )}
            <label>
              Username <span aria-hidden="true">*</span>
              <input
                autoComplete="username"
                value={form.username}
                onChange={(event) =>
                  setForm({ ...form, username: event.target.value })
                }
                placeholder={
                  isRegister ? "Choose a username" : "Enter your username"
                }
                required
              />
            </label>
            {isRegister && (
              <label>
                Email <span aria-hidden="true">*</span>
                <input
                  type="email"
                  autoComplete="email"
                  value={form.email}
                  onChange={(event) =>
                    setForm({ ...form, email: event.target.value })
                  }
                  placeholder="name@company.com"
                  required
                />
              </label>
            )}
            <label>
              Password <span aria-hidden="true">*</span>
              <span className="password-control">
                <input
                  type={passwordType}
                  autoComplete={
                    isRegister ? "new-password" : "current-password"
                  }
                  value={form.password}
                  onChange={(event) =>
                    setForm({ ...form, password: event.target.value })
                  }
                  placeholder="Enter your password"
                  required
                />
                <button
                  type="button"
                  className="password-toggle"
                  onClick={() => setShowPassword(!showPassword)}
                  aria-label={showPassword ? "Hide password" : "Show password"}
                >
                  {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                  <span>{showPassword ? "Hide" : "Show"}</span>
                </button>
              </span>
            </label>
            {isRegister && (
              <label>
                Confirm password <span aria-hidden="true">*</span>
                <span className="password-control">
                  <input
                    type={showConfirmPassword ? "text" : "password"}
                    autoComplete="new-password"
                    value={form.confirmPassword}
                    onChange={(event) =>
                      setForm({ ...form, confirmPassword: event.target.value })
                    }
                    placeholder="Re-enter your password"
                    required
                  />
                  <button
                    type="button"
                    className="password-toggle"
                    onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                    aria-label={
                      showConfirmPassword
                        ? "Hide confirmation password"
                        : "Show confirmation password"
                    }
                  >
                    {showConfirmPassword ? (
                      <EyeOff size={17} />
                    ) : (
                      <Eye size={17} />
                    )}
                    <span>{showConfirmPassword ? "Hide" : "Show"}</span>
                  </button>
                </span>
              </label>
            )}
            <button className="primary-button auth-submit" disabled={busy}>
              {busy
                ? isRegister
                  ? "Creating account..."
                  : "Signing in..."
                : isRegister
                  ? "Create Account"
                  : "Sign In"}
            </button>
          </form>

          {registrationEnabled && (
            <button
              className="auth-switch"
              onClick={() => switchMode(isRegister ? "login" : "register")}
            >
              {isRegister ? "Back to Sign In" : "Register (Development)"}
            </button>
          )}
        </div>
      </section>
    </main>
  );
}
