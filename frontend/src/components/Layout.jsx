import { Link } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export default function Layout({ title, subtitle, children }) {
  const { user, logout } = useAuth();
  const homePath = {
    ADMIN: "/admin",
    CANDIDATE: "/candidate",
    EVALUATOR: "/evaluator",
    PROCTOR: "/proctor",
  }[user?.role] || "/";

  return (
    <div className="app-shell">
      <div className="orb orb-one" />
      <div className="orb orb-two" />
      <header className="topbar">
        <div>
          <p className="eyebrow">Online Examination Workspace</p>
          <h1>{title}</h1>
          {subtitle ? <p className="subtitle">{subtitle}</p> : null}
        </div>
        <div className="topbar-actions">
          <div className="user-chip">
            <span>{user?.fullName}</span>
            <strong>{user?.role}</strong>
          </div>
          <Link className="ghost-link" to={homePath}>
            Dashboard
          </Link>
          <button className="secondary-button" onClick={logout}>
            Log out
          </button>
        </div>
      </header>
      <main>{children}</main>
    </div>
  );
}
