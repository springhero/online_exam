import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

const roleHome = {
  ADMIN: "/admin",
  CANDIDATE: "/candidate",
  EVALUATOR: "/evaluator",
  PROCTOR: "/proctor",
};

export default function LoginPage({ roleHint = "CANDIDATE" }) {
  const navigate = useNavigate();
  const location = useLocation();
  const { login } = useAuth();
  const accountByRole = {
    ADMIN: "admin@onlineexam.local",
    CANDIDATE: "candidate@onlineexam.local",
    EVALUATOR: "evaluator@onlineexam.local",
    PROCTOR: "proctor@onlineexam.local",
  };
  const [form, setForm] = useState({ email: accountByRole[roleHint], password: "Password@123" });
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const demoAccounts = [
    { role: "Candidate", email: "candidate@onlineexam.local" },
    { role: "Admin", email: "admin@onlineexam.local" },
    { role: "Evaluator", email: "evaluator@onlineexam.local" },
    { role: "Proctor", email: "proctor@onlineexam.local" },
  ];

  useEffect(() => {
    setForm({ email: accountByRole[roleHint], password: "Password@123" });
  }, [roleHint]);

  const handleSubmit = async (event) => {
    event.preventDefault();
    try {
      setLoading(true);
      setError("");
      const session = await login(form.email, form.password);
      navigate(location.state?.from || roleHome[session.user.role] || "/");
    } catch (submitError) {
      setError(submitError.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-shell">
      <section className="auth-showcase">
        <div className="brand-mark">OE</div>
        <p className="eyebrow">Online assessment platform</p>
        <h1>Secure digital exams for every role.</h1>
        <p>
          Candidate delivery, admin control, proctor monitoring, and evaluator scoring come together in a single
          assessment workspace.
        </p>
        <div className="showcase-stats">
          <div>
            <strong>4</strong>
            <span>role portals</span>
          </div>
          <div>
            <strong>Live</strong>
            <span>proctor signals</span>
          </div>
          <div>
            <strong>Auto</strong>
            <span>timer submit</span>
          </div>
        </div>
      </section>
      <section className="auth-panel">
        <p className="eyebrow">Exam Operations Suite</p>
        <h1>Candidate exam login</h1>
        <p className="subtitle">
          Sign in to start assigned exams, check device readiness, and continue active attempts.
        </p>
        <div className="login-mode-strip">
          {demoAccounts.map((account) => (
            <button
              className={form.email === account.email ? "account-chip active" : "account-chip"}
              key={account.email}
              type="button"
              onClick={() => setForm({ email: account.email, password: "Password@123" })}
            >
              {account.role}
            </button>
          ))}
        </div>
        <div className="role-url-strip">
          <Link to="/candidate/login">Candidate URL</Link>
          <Link to="/admin/login">Admin URL</Link>
          <Link to="/evaluator/login">Evaluator URL</Link>
          <Link to="/proctor/login">Proctor URL</Link>
        </div>
        <form className="stacked-form" onSubmit={handleSubmit}>
          <label>
            Email
            <input value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} />
          </label>
          <label>
            Password
            <input
              type="password"
              value={form.password}
              onChange={(event) => setForm({ ...form, password: event.target.value })}
            />
          </label>
          {error ? <div className="error-banner">{error}</div> : null}
          <button className="primary-button" disabled={loading}>
            {loading ? "Signing in..." : "Sign in"}
          </button>
        </form>
        <div className="inline-actions">
          <Link to="/register">Create candidate account</Link>
        </div>
        <div className="credential-grid">
          {demoAccounts.map((account) => (
            <div key={account.email}>
              <strong>{account.role}</strong>
              <span>{account.email}</span>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
