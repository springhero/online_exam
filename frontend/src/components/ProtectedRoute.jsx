import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

const roleHome = {
  ADMIN: "/admin",
  CANDIDATE: "/candidate",
  EVALUATOR: "/evaluator",
  PROCTOR: "/proctor",
};

const roleLogin = {
  ADMIN: "/admin/login",
  CANDIDATE: "/candidate/login",
  EVALUATOR: "/evaluator/login",
  PROCTOR: "/proctor/login",
};

export default function ProtectedRoute({ children, requiredRole }) {
  const { isAuthenticated, user } = useAuth();
  const location = useLocation();

  if (!isAuthenticated) {
    return <Navigate to={roleLogin[requiredRole] || "/login"} replace state={{ from: location.pathname }} />;
  }

  if (requiredRole && user?.role !== requiredRole) {
    return <Navigate to={roleHome[user?.role] || "/login"} replace />;
  }

  return children;
}
