import { useDeferredValue, useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { apiRequest } from "../api/client";
import ExamBuilder from "../components/ExamBuilder";
import Layout from "../components/Layout";
import StatusPill from "../components/StatusPill";
import { useAuth } from "../context/AuthContext";

function StatCard({ label, value }) {
  return (
    <article className="stat-card">
      <span>{label}</span>
      <strong>{value}</strong>
    </article>
  );
}

const dashboardCopy = {
  ADMIN: {
    title: "Assessment operations console",
    subtitle: "Create exams, assign candidates, reset attempts, and monitor every live assessment from one command center.",
  },
  CANDIDATE: {
    title: "Candidate assessment portal",
    subtitle: "View assigned exams, run device checks, and continue active test sessions.",
  },
  EVALUATOR: {
    title: "Evaluator scoring workspace",
    subtitle: "Review subjective answers with anonymized candidate details and submit scores.",
  },
  PROCTOR: {
    title: "Proctor monitoring console",
    subtitle: "Track live sessions, browser events, heartbeat activity, and candidate risk signals.",
  },
};

export default function DashboardPage() {
  const { token, user } = useAuth();
  const [dashboard, setDashboard] = useState(null);
  const [exams, setExams] = useState([]);
  const [candidates, setCandidates] = useState([]);
  const [pendingEvaluations, setPendingEvaluations] = useState([]);
  const [monitoring, setMonitoring] = useState([]);
  const [searchTerm, setSearchTerm] = useState("");
  const [statusMessage, setStatusMessage] = useState("");
  const [loading, setLoading] = useState(true);
  const [savingExam, setSavingExam] = useState(false);
  const deferredSearch = useDeferredValue(searchTerm);

  const loadData = async () => {
    setLoading(true);
    try {
      const dashboardData = await apiRequest("/api/dashboard", { token });
      const examData = await apiRequest("/api/exams", { token });
      setDashboard(dashboardData);
      setExams(examData);

      if (user.role === "ADMIN") {
        const candidateData = await apiRequest("/api/exams/candidates", { token });
        setCandidates(candidateData);
      }
      if (user.role === "EVALUATOR" || user.role === "ADMIN") {
        const evaluationData = await apiRequest("/api/evaluations/pending", { token });
        setPendingEvaluations(evaluationData);
      }
      if (user.role === "PROCTOR" || user.role === "ADMIN") {
        const monitoringData = await apiRequest("/api/proctoring/attempts", { token });
        setMonitoring(monitoringData);
      }
    } catch (error) {
      setStatusMessage(error.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [token, user.role]);

  const filteredExams = useMemo(() => {
    const term = deferredSearch.trim().toLowerCase();
    if (!term) {
      return exams;
    }
    return exams.filter(
      (exam) => exam.title.toLowerCase().includes(term) || exam.subject.toLowerCase().includes(term)
    );
  }, [deferredSearch, exams]);

  const handleExamSubmit = async (payload) => {
    setSavingExam(true);
    try {
      await apiRequest("/api/exams", {
        method: "POST",
        token,
        body: payload,
      });
      setStatusMessage("Exam saved successfully.");
      await loadData();
    } catch (error) {
      setStatusMessage(error.message);
    } finally {
      setSavingExam(false);
    }
  };

  const submitEvaluation = async (attemptId, answers) => {
    await apiRequest(`/api/evaluations/attempts/${attemptId}`, {
      method: "POST",
      token,
      body: { answers },
    });
    setStatusMessage("Evaluation submitted.");
    await loadData();
  };

  const assignCandidates = async (examId, candidateIds) => {
    await apiRequest(`/api/exams/${examId}/candidates`, {
      method: "POST",
      token,
      body: { candidateIds },
    });
    setStatusMessage("Candidate access updated.");
    await loadData();
  };

  const resetCandidateAttempt = async (examId, candidateId) => {
    await apiRequest(`/api/exams/${examId}/candidates/${candidateId}/attempt`, {
      method: "DELETE",
      token,
    });
    setStatusMessage("Candidate attempt reset. They can start the exam again.");
    await loadData();
  };

  const copy = dashboardCopy[user.role] || dashboardCopy.CANDIDATE;

  return (
    <Layout
      title={copy.title}
      subtitle={copy.subtitle}
    >
      <section className="role-url-panel">
        <div>
          <span>Role URL</span>
          <strong>{window.location.origin}/{user.role.toLowerCase()}</strong>
        </div>
        <div>
          <span>Login URL</span>
          <strong>{window.location.origin}/{user.role.toLowerCase()}/login</strong>
        </div>
      </section>

      {statusMessage ? <div className="info-banner">{statusMessage}</div> : null}

      {dashboard ? (
        <section className="stats-grid">
          <StatCard label="Total Exams" value={dashboard.totalExams} />
          <StatCard label="Published" value={dashboard.publishedExams} />
          <StatCard label="Candidates" value={dashboard.totalCandidates} />
          <StatCard label="Active Attempts" value={dashboard.activeAttempts} />
          <StatCard label="Flagged Sessions" value={dashboard.flaggedAttempts} />
          <StatCard label="Pending Evaluation" value={dashboard.pendingEvaluations} />
        </section>
      ) : null}

      <section className="panel">
        <div className="panel-heading spread">
          <div>
            <h2>Exam library</h2>
            <p>{loading ? "Refreshing exam feed..." : "Search and launch live or draft exams."}</p>
          </div>
          <input
            className="search-input"
            placeholder="Search by title or subject"
            value={searchTerm}
            onChange={(event) => setSearchTerm(event.target.value)}
          />
        </div>
        <div className="exam-grid">
          {filteredExams.map((exam) => (
            <article className="exam-card" key={exam.id}>
              <div className="card-topline">
                <StatusPill tone={exam.mode === "PROCTORED" ? "warning" : "success"}>{exam.mode}</StatusPill>
                <StatusPill>{exam.status}</StatusPill>
              </div>
              <h3>{exam.title}</h3>
              <p>{exam.subject}</p>
              <dl className="meta-grid">
                <div>
                  <dt>Duration</dt>
                  <dd>{exam.durationMinutes} mins</dd>
                </div>
                <div>
                  <dt>Marks</dt>
                  <dd>{exam.totalMarks}</dd>
                </div>
                <div>
                  <dt>Attempt</dt>
                  <dd>{exam.attemptStatus}</dd>
                </div>
                <div>
                  <dt>Score</dt>
                  <dd>{exam.score ?? "-"}</dd>
                </div>
              </dl>
              {user.role === "CANDIDATE" ? (
                <Link className="primary-button inline-button" to={`/candidate/exam/${exam.id}`}>
                  {exam.attemptStatus === "NOT_STARTED" ? "Open exam" : "Resume exam"}
                </Link>
              ) : null}
            </article>
          ))}
        </div>
      </section>

      {user.role === "ADMIN" ? (
        <>
          <AdminCandidateAccess
            exams={exams}
            candidates={candidates}
            onAssign={assignCandidates}
            onReset={resetCandidateAttempt}
          />
          <ExamBuilder candidates={candidates} onSubmit={handleExamSubmit} isSubmitting={savingExam} />
        </>
      ) : null}

      {(user.role === "EVALUATOR" || user.role === "ADMIN") && pendingEvaluations.length > 0 ? (
        <section className="panel">
          <div className="panel-heading">
            <h2>Pending evaluation</h2>
            <p>Subjective answers remain anonymized while scoring.</p>
          </div>
          <div className="stack-list">
            {pendingEvaluations.map((attempt) => (
              <EvaluationCard key={attempt.attemptId} attempt={attempt} onSubmit={submitEvaluation} />
            ))}
          </div>
        </section>
      ) : null}

      {(user.role === "PROCTOR" || user.role === "ADMIN") ? (
        <section className="panel">
          <div className="panel-heading">
            <h2>Live monitoring</h2>
            <p>Client-side proctoring events, heartbeat health, and suspicion scoring.</p>
          </div>
          <div className="stack-list">
            {monitoring.map((session) => (
              <article className="monitor-card" key={session.attemptId}>
                <div className="monitor-row">
                  <div>
                    <h3>{session.examTitle}</h3>
                    <p>{session.candidateCode}</p>
                  </div>
                  <div className="monitor-metrics">
                    <StatusPill tone={session.suspicionLevel > 2 ? "danger" : "success"}>
                      Suspicion {session.suspicionLevel}
                    </StatusPill>
                    <span>Tab switches: {session.tabSwitchCount}</span>
                    <span>Fullscreen exits: {session.fullscreenExitCount}</span>
                  </div>
                </div>
                <div className="live-camera-frame">
                  <strong>Live camera</strong>
                  {session.liveSnapshotDataUrl ? (
                    <img src={session.liveSnapshotDataUrl} alt={`${session.candidateCode} live camera snapshot`} />
                  ) : (
                    <span className="subtitle">Waiting for candidate camera feed...</span>
                  )}
                  {session.recordingDataUrl ? (
                    <a className="recording-link" href={session.recordingDataUrl} target="_blank" rel="noreferrer">
                      View completed recording
                    </a>
                  ) : (
                    <span className="subtitle">Recording will appear after test submission.</span>
                  )}
                </div>
                <div className="event-list">
                  {session.recentEvents.map((event) => (
                    <div className="event-chip" key={event.id}>
                      <strong>{event.type}</strong>
                      <span>{event.details || "No details"}</span>
                    </div>
                  ))}
                </div>
              </article>
            ))}
          </div>
        </section>
      ) : null}
    </Layout>
  );
}

function AdminCandidateAccess({ exams, candidates, onAssign, onReset }) {
  const [selectedExamId, setSelectedExamId] = useState(exams[0]?.id || "");
  const [selectedCandidateIds, setSelectedCandidateIds] = useState([]);
  const [resetCandidateId, setResetCandidateId] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!selectedExamId && exams[0]?.id) {
      setSelectedExamId(exams[0].id);
    }
  }, [exams, selectedExamId]);

  const selectedExam = exams.find((exam) => String(exam.id) === String(selectedExamId));

  const handleAssign = async () => {
    setBusy(true);
    try {
      await onAssign(Number(selectedExamId), selectedCandidateIds);
      setSelectedCandidateIds([]);
    } finally {
      setBusy(false);
    }
  };

  const handleReset = async () => {
    if (!window.confirm("Reset this candidate attempt? Their submitted answers and score for this exam will be removed.")) {
      return;
    }
    setBusy(true);
    try {
      await onReset(Number(selectedExamId), Number(resetCandidateId));
      setResetCandidateId("");
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="panel admin-access-panel">
      <div className="panel-heading spread">
        <div>
          <h2>Candidate exam access</h2>
          <p>Add candidates to an existing exam or reset a candidate attempt for a fresh test journey.</p>
        </div>
        {selectedExam ? <StatusPill>{selectedExam.status}</StatusPill> : null}
      </div>
      <div className="grid two-col">
        <label>
          Exam
          <select value={selectedExamId} onChange={(event) => setSelectedExamId(event.target.value)}>
            {exams.map((exam) => (
              <option key={exam.id} value={exam.id}>
                {exam.title}
              </option>
            ))}
          </select>
        </label>
        <label>
          Reset candidate
          <select value={resetCandidateId} onChange={(event) => setResetCandidateId(event.target.value)}>
            <option value="">Select candidate</option>
            {candidates.map((candidate) => (
              <option key={candidate.id} value={candidate.id}>
                {candidate.fullName}
              </option>
            ))}
          </select>
        </label>
      </div>
      <div className="access-manager">
        <label>
          Add candidates to exam
          <select
            multiple
            value={selectedCandidateIds.map(String)}
            onChange={(event) =>
              setSelectedCandidateIds(Array.from(event.target.selectedOptions, (option) => Number(option.value)))
            }
          >
            {candidates.map((candidate) => (
              <option key={candidate.id} value={candidate.id}>
                {candidate.fullName} - {candidate.email}
              </option>
            ))}
          </select>
        </label>
        <div className="access-actions">
          <button
            type="button"
            className="primary-button"
            disabled={!selectedExamId || selectedCandidateIds.length === 0 || busy}
            onClick={handleAssign}
          >
            Add Candidate
          </button>
          <button
            type="button"
            className="danger-button"
            disabled={!selectedExamId || !resetCandidateId || busy}
            onClick={handleReset}
          >
            Reset Exam
          </button>
        </div>
      </div>
    </section>
  );
}

function EvaluationCard({ attempt, onSubmit }) {
  const [answers, setAnswers] = useState(
    attempt.answers.map((answer) => ({
      answerId: answer.answerId,
      awardedScore: answer.awardedScore ?? 0,
      feedback: answer.feedback ?? "",
    }))
  );

  return (
    <article className="evaluation-card">
      <div className="panel-heading spread">
        <div>
          <h3>{attempt.examTitle}</h3>
          <p>{attempt.candidateCode}</p>
        </div>
        <StatusPill tone="warning">Auto Score {attempt.autoScore}</StatusPill>
      </div>
      {attempt.answers.map((answer, index) => (
        <div className="question-card" key={answer.answerId}>
          <strong>{answer.questionPrompt}</strong>
          <p>{answer.answerText || "No answer submitted"}</p>
          <div className="grid two-col">
            <label>
              Awarded Score / {answer.maxScore}
              <input
                type="number"
                min="0"
                max={answer.maxScore}
                value={answers[index].awardedScore}
                onChange={(event) =>
                  setAnswers((current) =>
                    current.map((item, itemIndex) =>
                      itemIndex === index ? { ...item, awardedScore: Number(event.target.value) } : item
                    )
                  )
                }
              />
            </label>
            <label>
              Feedback
              <input
                value={answers[index].feedback}
                onChange={(event) =>
                  setAnswers((current) =>
                    current.map((item, itemIndex) =>
                      itemIndex === index ? { ...item, feedback: event.target.value } : item
                    )
                  )
                }
              />
            </label>
          </div>
        </div>
      ))}
      <div className="button-row">
        <button className="primary-button" onClick={() => onSubmit(attempt.attemptId, answers)}>
          Submit Evaluation
        </button>
      </div>
    </article>
  );
}
