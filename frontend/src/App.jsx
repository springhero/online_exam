import { Navigate, Route, Routes, useParams } from "react-router-dom";
import ProtectedRoute from "./components/ProtectedRoute";
import { useAuth } from "./context/AuthContext";
import DashboardPage from "./pages/DashboardPage";
import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import CandidateExamPage from "./pages/CandidateExamPage";

const roleHome = {
  ADMIN: "/admin",
  CANDIDATE: "/candidate",
  EVALUATOR: "/evaluator",
  PROCTOR: "/proctor",
};

function HomeRedirect() {
  const { user } = useAuth();
  return <Navigate to={roleHome[user?.role] || "/login"} replace />;
}

function LegacyExamRedirect() {
  const { examId } = useParams();
  return <Navigate to={`/candidate/exam/${examId}`} replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/candidate/login" element={<LoginPage roleHint="CANDIDATE" />} />
      <Route path="/admin/login" element={<LoginPage roleHint="ADMIN" />} />
      <Route path="/evaluator/login" element={<LoginPage roleHint="EVALUATOR" />} />
      <Route path="/proctor/login" element={<LoginPage roleHint="PROCTOR" />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route
        path="/"
        element={
          <ProtectedRoute>
            <HomeRedirect />
          </ProtectedRoute>
        }
      />
      {["admin", "candidate", "evaluator", "proctor"].map((rolePath) => (
        <Route
          key={rolePath}
          path={`/${rolePath}`}
          element={
            <ProtectedRoute requiredRole={rolePath.toUpperCase()}>
              <DashboardPage rolePath={rolePath} />
            </ProtectedRoute>
          }
        />
      ))}
      <Route
        path="/candidate/exam/:examId"
        element={
          <ProtectedRoute requiredRole="CANDIDATE">
            <CandidateExamPage />
          </ProtectedRoute>
        }
      />
      <Route path="/exam/:examId" element={<LegacyExamRedirect />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
