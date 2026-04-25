import { useEffect, useMemo, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { apiRequest } from "../api/client";
import Layout from "../components/Layout";
import StatusPill from "../components/StatusPill";
import { useAuth } from "../context/AuthContext";

const emptyReadiness = {
  camera: { ok: false, label: "Checking camera..." },
  microphone: { ok: false, label: "Checking microphone..." },
  browser: { ok: false, label: "Checking browser..." },
  fullscreen: { ok: false, label: "Checking fullscreen..." },
};

function parseServerDate(value) {
  if (!value) {
    return null;
  }
  return new Date(`${value}${value.endsWith("Z") ? "" : "Z"}`).getTime();
}

function dataUrlFromBlob(blob) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onloadend = () => resolve(reader.result);
    reader.onerror = reject;
    reader.readAsDataURL(blob);
  });
}

export default function CandidateExamPage() {
  const { examId } = useParams();
  const navigate = useNavigate();
  const { token, user } = useAuth();
  const [exam, setExam] = useState(null);
  const [starting, setStarting] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState("");
  const [clock, setClock] = useState(Date.now());
  const [currentQuestionIndex, setCurrentQuestionIndex] = useState(0);
  const [readiness, setReadiness] = useState(emptyReadiness);
  const [fiveMinuteAlertShown, setFiveMinuteAlertShown] = useState(false);
  const [autoSubmitMessageShown, setAutoSubmitMessageShown] = useState(false);
  const [submitOverlayOpen, setSubmitOverlayOpen] = useState(false);
  const [timeWarning, setTimeWarning] = useState("");
  const [aadhaar, setAadhaar] = useState({ lastFour: "", consent: false, verified: false, loading: false });
  const videoRef = useRef(null);
  const canvasRef = useRef(null);
  const mediaRecorderRef = useRef(null);
  const recordingChunksRef = useRef([]);
  const autoSubmittingRef = useRef(false);

  const loadExam = async () => {
    const data = await apiRequest(`/api/exams/${examId}`, { token });
    setExam(data);
  };

  useEffect(() => {
    loadExam();
  }, [examId, token]);

  useEffect(() => {
    let cancelled = false;
    let stream;

    const runReadinessCheck = async () => {
      const browserOk = Boolean(
        window.fetch &&
          window.localStorage &&
          window.Promise &&
          navigator.mediaDevices?.getUserMedia
      );
      const fullscreenOk = Boolean(document.documentElement.requestFullscreen);
      const next = {
        camera: {
          ok: false,
          label: navigator.mediaDevices?.getUserMedia ? "Camera permission needed" : "Camera API unavailable",
        },
        microphone: {
          ok: false,
          label: navigator.mediaDevices?.getUserMedia ? "Microphone permission needed" : "Microphone API unavailable",
        },
        browser: {
          ok: browserOk,
          label: browserOk ? "Browser is compatible" : "Use a modern Chrome, Edge, or Firefox browser",
        },
        fullscreen: {
          ok: fullscreenOk,
          label: fullscreenOk ? "Fullscreen is supported" : "Fullscreen is not supported",
        },
      };

      if (navigator.mediaDevices?.getUserMedia) {
        try {
          stream = await navigator.mediaDevices.getUserMedia({ video: true, audio: true });
          next.camera = { ok: stream.getVideoTracks().length > 0, label: "Camera connected" };
          next.microphone = { ok: stream.getAudioTracks().length > 0, label: "Microphone connected" };
        } catch (error) {
          next.camera = { ok: false, label: "Camera permission blocked or unavailable" };
          next.microphone = { ok: false, label: "Microphone permission blocked or unavailable" };
        }
      }

      if (!cancelled) {
        setReadiness(next);
      }
    };

    runReadinessCheck();

    return () => {
      cancelled = true;
      stream?.getTracks?.().forEach((track) => track.stop());
    };
  }, []);

  useEffect(() => {
    const intervalId = window.setInterval(() => setClock(Date.now()), 1000);
    return () => window.clearInterval(intervalId);
  }, []);

  useEffect(() => {
    if (!exam?.attemptId || exam.mode !== "PROCTORED" || exam.attemptStatus !== "IN_PROGRESS") {
      return;
    }

    const record = (type, severity, details) =>
      apiRequest(`/api/proctoring/attempts/${exam.attemptId}/events`, {
        method: "POST",
        token,
        body: { type, severity, details },
      }).catch(() => null);

    const heartbeatId = window.setInterval(() => {
      record("HEARTBEAT", 0, "Candidate session heartbeat");
    }, 15000);

    const handleVisibility = () => {
      if (document.hidden) {
        record("TAB_SWITCH", 2, "Candidate switched away from exam tab");
      }
    };

    const handleFullscreen = () => {
      if (!document.fullscreenElement) {
        record("FULLSCREEN_EXIT", 2, "Fullscreen mode exited");
      }
    };

    document.addEventListener("visibilitychange", handleVisibility);
    document.addEventListener("fullscreenchange", handleFullscreen);

    let snapshotId;
    let recorderStream;

    if (navigator.mediaDevices?.getUserMedia) {
      navigator.mediaDevices
        .getUserMedia({ video: true, audio: true })
        .then((stream) => {
          recorderStream = stream;
          if (videoRef.current) {
            videoRef.current.srcObject = stream;
          }
          if (window.MediaRecorder) {
            recordingChunksRef.current = [];
            mediaRecorderRef.current = new MediaRecorder(stream);
            mediaRecorderRef.current.ondataavailable = (event) => {
              if (event.data.size > 0) {
                recordingChunksRef.current.push(event.data);
              }
            };
            mediaRecorderRef.current.start(10000);
          }
          snapshotId = window.setInterval(() => {
            const video = videoRef.current;
            const canvas = canvasRef.current;
            if (!video || !canvas || video.readyState < 2) {
              return;
            }
            canvas.width = 240;
            canvas.height = 160;
            canvas.getContext("2d").drawImage(video, 0, 0, canvas.width, canvas.height);
            apiRequest(`/api/attempts/${exam.attemptId}/live-snapshot`, {
              method: "PUT",
              token,
              body: { dataUrl: canvas.toDataURL("image/jpeg", 0.55) },
            }).catch(() => null);
          }, 5000);
        })
        .catch(() => {
          record("FACE_MISSING", 1, "Camera permission unavailable");
        });
    } else {
      record("FACE_MISSING", 1, "Camera API unavailable");
    }

    return () => {
      window.clearInterval(heartbeatId);
      window.clearInterval(snapshotId);
      document.removeEventListener("visibilitychange", handleVisibility);
      document.removeEventListener("fullscreenchange", handleFullscreen);
      if (mediaRecorderRef.current?.state === "recording") {
        mediaRecorderRef.current.stop();
      }
      const stream = videoRef.current?.srcObject;
      stream?.getTracks?.().forEach((track) => track.stop());
      recorderStream?.getTracks?.().forEach((track) => track.stop());
    };
  }, [exam, token]);

  const remainingSeconds = useMemo(() => {
    if (!exam?.attemptStartedAt) {
      return exam?.durationMinutes ? exam.durationMinutes * 60 : 0;
    }
    const started = parseServerDate(exam.attemptStartedAt);
    const end = started + exam.durationMinutes * 60 * 1000;
    return Math.max(0, Math.floor((end - clock) / 1000));
  }, [clock, exam]);

  const currentQuestion = exam?.questions?.[currentQuestionIndex];
  const totalQuestions = exam?.questions?.length || 0;
  const answeredCount = useMemo(() => {
    if (!exam?.questions) {
      return 0;
    }
    return exam.questions.filter((question) =>
      question.type === "SHORT_TEXT" || question.type === "SUBJECTIVE"
        ? Boolean(question.answerText?.trim())
        : Boolean(question.selectedOptions)
    ).length;
  }, [exam]);
  const readinessItems = Object.entries(readiness);
  const readinessPassed = readinessItems.every(([, item]) => item.ok);
  const aadhaarReady = !exam?.aadhaarAuthenticationRequired || aadhaar.verified || exam?.attemptAadhaarVerified;
  const timerTone = remainingSeconds <= 5 * 60 ? "danger" : remainingSeconds <= 15 * 60 ? "warning" : "";
  const formattedTime = `${String(Math.floor(remainingSeconds / 60)).padStart(2, "0")}:${String(
    remainingSeconds % 60
  ).padStart(2, "0")}`;

  useEffect(() => {
    setCurrentQuestionIndex(0);
  }, [examId]);

  useEffect(() => {
    if (!exam?.questions?.length) {
      return;
    }
    setCurrentQuestionIndex((index) => Math.min(index, exam.questions.length - 1));
  }, [exam?.questions?.length]);

  useEffect(() => {
    if (exam?.attemptStatus !== "IN_PROGRESS") {
      setFiveMinuteAlertShown(false);
      setAutoSubmitMessageShown(false);
      autoSubmittingRef.current = false;
      return;
    }

    if (remainingSeconds <= 5 * 60 && remainingSeconds > 0 && !fiveMinuteAlertShown) {
      setTimeWarning("Only 5 minutes are remaining. Please review and submit your test soon.");
      setFiveMinuteAlertShown(true);
    }

    if (remainingSeconds === 0 && !autoSubmittingRef.current) {
      autoSubmittingRef.current = true;
      setAutoSubmitMessageShown(true);
      submitExam({ auto: true });
    }
  }, [exam?.attemptStatus, remainingSeconds, fiveMinuteAlertShown]);

  const handleStart = async () => {
    try {
      setStarting(true);
      setMessage("");
      await apiRequest(`/api/attempts/exam/${examId}/start`, {
        method: "POST",
        token,
      });
      if (document.documentElement.requestFullscreen) {
        document.documentElement.requestFullscreen().catch(() => null);
      }
      await loadExam();
    } catch (error) {
      setMessage(error.message);
    } finally {
      setStarting(false);
    }
  };

  const updateQuestion = (questionId, updater) => {
    setExam((current) => ({
      ...current,
      questions: current.questions.map((item) => (item.id === questionId ? updater(item) : item)),
    }));
  };

  const saveAnswer = async (questionId, payload) => {
    await apiRequest(`/api/attempts/${exam.attemptId}/answers`, {
      method: "PUT",
      token,
      body: { questionId, ...payload },
    });
  };

  const verifyAadhaar = async () => {
    try {
      setAadhaar((current) => ({ ...current, loading: true }));
      setMessage("");
      await apiRequest(`/api/attempts/exam/${examId}/aadhaar/verify`, {
        method: "POST",
        token,
        body: { aadhaarLastFour: aadhaar.lastFour, biometricConsent: aadhaar.consent },
      });
      setAadhaar((current) => ({ ...current, verified: true, loading: false }));
      await loadExam();
    } catch (error) {
      setAadhaar((current) => ({ ...current, loading: false }));
      setMessage(error.message);
    }
  };

  const uploadRecording = async () => {
    if (!exam?.attemptId || !recordingChunksRef.current.length) {
      return;
    }
    const blob = new Blob(recordingChunksRef.current, { type: "video/webm" });
    const dataUrl = await dataUrlFromBlob(blob);
    await apiRequest(`/api/attempts/${exam.attemptId}/recording`, {
      method: "PUT",
      token,
      body: { dataUrl },
    });
  };

  const persistQuestionAnswer = async (question) => {
    if (!question) {
      return;
    }
    if (question.type === "SHORT_TEXT" || question.type === "SUBJECTIVE") {
      await saveAnswer(question.id, { selectedOptions: "", answerText: question.answerText || "" });
      return;
    }
    await saveAnswer(question.id, { selectedOptions: question.selectedOptions || "", answerText: "" });
  };

  const submitCurrentAnswer = async () => {
    try {
      setMessage("");
      await persistQuestionAnswer(currentQuestion);
      setCurrentQuestionIndex((index) => Math.min(totalQuestions - 1, index + 1));
    } catch (error) {
      setMessage(error.message);
    }
  };

  const submitExam = async ({ auto = false } = {}) => {
    try {
      setSubmitting(true);
      await persistQuestionAnswer(currentQuestion);
      if (mediaRecorderRef.current?.state === "recording") {
        await new Promise((resolve) => {
          mediaRecorderRef.current.onstop = resolve;
          mediaRecorderRef.current.stop();
        });
      }
      await uploadRecording();
      const result = await apiRequest(`/api/attempts/${exam.attemptId}/submit`, {
        method: "POST",
        token,
      });
      setMessage(
        `${auto ? "Time is complete. Your test was auto submitted." : "Submitted successfully."} Current score: ${
          result.totalScore
        }. Suspicion level: ${result.suspicionLevel}.`
      );
      await loadExam();
      if (!auto) {
        navigate("/candidate");
      }
    } catch (error) {
      setMessage(error.message);
      autoSubmittingRef.current = false;
    } finally {
      setSubmitting(false);
      setSubmitOverlayOpen(false);
    }
  };

  const renderQuestionInput = (question) => {
    if (question.type === "SINGLE_CHOICE") {
      return (
        <div className="option-list">
          {question.options.map((option) => (
            <label
              key={`${question.id}-${option}`}
              className={`option-row ${question.selectedOptions === option ? "selected" : ""}`}
            >
              <input
                type="radio"
                name={`question-${question.id}`}
                checked={question.selectedOptions === option}
                disabled={exam.attemptStatus !== "IN_PROGRESS"}
                onChange={async () => {
                  updateQuestion(question.id, (item) => ({ ...item, selectedOptions: option }));
                  await saveAnswer(question.id, { selectedOptions: option, answerText: "" });
                }}
              />
              <span>{option}</span>
            </label>
          ))}
        </div>
      );
    }

    if (question.type === "MULTI_CHOICE") {
      return (
        <div className="option-list">
          {question.options.map((option) => {
            const selections = question.selectedOptions ? question.selectedOptions.split(",") : [];
            const checked = selections.includes(option);
            return (
              <label key={`${question.id}-${option}`} className={`option-row ${checked ? "selected" : ""}`}>
                <input
                  type="checkbox"
                  checked={checked}
                  disabled={exam.attemptStatus !== "IN_PROGRESS"}
                  onChange={async (event) => {
                    const nextSelections = event.target.checked
                      ? [...selections, option]
                      : selections.filter((item) => item !== option);
                    const joined = nextSelections.join(",");
                    updateQuestion(question.id, (item) => ({ ...item, selectedOptions: joined }));
                    await saveAnswer(question.id, { selectedOptions: joined, answerText: "" });
                  }}
                />
                <span>{option}</span>
              </label>
            );
          })}
        </div>
      );
    }

    if (question.type === "SHORT_TEXT" || question.type === "SUBJECTIVE") {
      return (
        <textarea
          rows={question.type === "SUBJECTIVE" ? 8 : 4}
          value={question.answerText || ""}
          disabled={exam.attemptStatus !== "IN_PROGRESS"}
          onChange={(event) => {
            const value = event.target.value;
            updateQuestion(question.id, (item) => ({ ...item, answerText: value }));
          }}
          onBlur={async (event) => {
            await saveAnswer(question.id, { selectedOptions: "", answerText: event.target.value });
          }}
        />
      );
    }

    return null;
  };

  if (user.role !== "CANDIDATE") {
    return (
      <Layout title="Exam access" subtitle="Only candidates can take exams.">
        <div className="panel">This route is reserved for candidate exam sessions.</div>
      </Layout>
    );
  }

  return (
    <Layout
      title={exam?.title || "Candidate Exam"}
      subtitle="Answer questions, auto-save your progress, and submit for evaluation."
    >
      {message ? <div className="info-banner">{message}</div> : null}
      {timeWarning ? (
        <div className="warning-banner">
          <strong>Time alert</strong>
          <span>{timeWarning}</span>
        </div>
      ) : null}
      {!exam ? (
        <div className="panel">Loading exam...</div>
      ) : (
        <>
          <section className="panel">
            <div className="exam-hero">
              <div>
                <p className="eyebrow">{exam.subject}</p>
                <h2>{exam.title}</h2>
                <p>{exam.description}</p>
              </div>
              <div className="monitor-metrics">
                <StatusPill tone={exam.mode === "PROCTORED" ? "warning" : "success"}>{exam.mode}</StatusPill>
                <StatusPill>{exam.attemptStatus}</StatusPill>
                <span className={`timer-chip ${timerTone}`}>
                  <span className="clock-icon" aria-hidden="true" />
                  {formattedTime}
                </span>
              </div>
            </div>
            <div className="exam-summary-strip">
              <div>
                <span>Duration</span>
                <strong>{exam.durationMinutes} mins</strong>
              </div>
              <div>
                <span>Questions</span>
                <strong>{totalQuestions}</strong>
              </div>
              <div>
                <span>Answered</span>
                <strong>{answeredCount}/{totalQuestions}</strong>
              </div>
              <div>
                <span>Total marks</span>
                <strong>{exam.totalMarks}</strong>
              </div>
            </div>
            <video ref={videoRef} className="hidden-proctor-video" autoPlay muted playsInline />
            <canvas ref={canvasRef} className="hidden-proctor-video" />
            {!exam.attemptId || exam.attemptStatus === "NOT_STARTED" ? (
              <div className="start-gate">
                <div className="readiness-grid">
                  {readinessItems.map(([key, item]) => (
                    <div className={`readiness-card ${item.ok ? "ready" : "blocked"}`} key={key}>
                      <span>{item.ok ? "OK" : "!"}</span>
                      <div>
                        <strong>{key}</strong>
                        <p>{item.label}</p>
                      </div>
                    </div>
                  ))}
                </div>
                {exam.aadhaarAuthenticationRequired ? (
                  <div className={`aadhaar-card ${aadhaarReady ? "verified" : ""}`}>
                    <div>
                      <strong>Aadhaar verification required</strong>
                      <p>Verify candidate identity before starting this exam.</p>
                    </div>
                    <div className="aadhaar-controls">
                      <input
                        inputMode="numeric"
                        maxLength="4"
                        placeholder="Last 4 digits"
                        value={aadhaar.lastFour}
                        onChange={(event) =>
                          setAadhaar((current) => ({
                            ...current,
                            lastFour: event.target.value.replace(/\D/g, "").slice(0, 4),
                          }))
                        }
                        disabled={aadhaarReady}
                      />
                      <label className="inline-check">
                        <input
                          type="checkbox"
                          checked={aadhaar.consent}
                          disabled={aadhaarReady}
                          onChange={(event) => setAadhaar((current) => ({ ...current, consent: event.target.checked }))}
                        />
                        Biometric consent
                      </label>
                      <button
                        className="secondary-button"
                        type="button"
                        onClick={verifyAadhaar}
                        disabled={aadhaarReady || aadhaar.loading}
                      >
                        {aadhaarReady ? "Verified" : aadhaar.loading ? "Verifying..." : "Verify"}
                      </button>
                    </div>
                  </div>
                ) : null}
                <button
                  className="primary-button start-button"
                  onClick={handleStart}
                  disabled={starting || !readinessPassed || !aadhaarReady}
                >
                  {starting ? "Starting..." : "Start Exam"}
                </button>
                {!readinessPassed ? (
                  <p className="helper-text">Allow camera and microphone permissions and use a compatible browser to start.</p>
                ) : null}
              </div>
            ) : null}
          </section>

          {exam.attemptStatus === "IN_PROGRESS" && currentQuestion ? (
            <section className="exam-workspace">
              <aside className="question-nav" aria-label="Question navigation">
                {exam.questions.map((question, index) => {
                  const answered =
                    question.type === "SHORT_TEXT" || question.type === "SUBJECTIVE"
                      ? Boolean(question.answerText?.trim())
                      : Boolean(question.selectedOptions);
                  return (
                    <div
                      className={`question-dot ${index === currentQuestionIndex ? "active" : ""} ${
                        answered ? "answered" : ""
                      }`}
                      key={question.id}
                      aria-current={index === currentQuestionIndex ? "step" : undefined}
                    >
                      {index + 1}
                    </div>
                  );
                })}
              </aside>
              <article className="question-card question-focus">
                <div className="panel-heading spread">
                  <div>
                    <p className="eyebrow">
                      Question {currentQuestionIndex + 1} of {totalQuestions}
                    </p>
                    <strong>{currentQuestion.maxScore} marks</strong>
                  </div>
                  <StatusPill>{currentQuestion.type.replace("_", " ")}</StatusPill>
                </div>
                <p className="question-prompt">{currentQuestion.prompt}</p>
                {renderQuestionInput(currentQuestion)}
                {currentQuestion.awardedScore !== null && currentQuestion.awardedScore !== undefined ? (
                  <div className="feedback-box">
                    <strong>Score: {currentQuestion.awardedScore}</strong>
                    <p>{currentQuestion.feedback || "No evaluator feedback added."}</p>
                  </div>
                ) : null}
                <div className="button-row exam-actions">
                  <button
                    className="secondary-button"
                    onClick={() => setCurrentQuestionIndex((index) => Math.max(0, index - 1))}
                    disabled={currentQuestionIndex === 0}
                  >
                    Back
                  </button>
                  {currentQuestionIndex < totalQuestions - 1 ? (
                    <button
                      className="primary-button"
                      onClick={submitCurrentAnswer}
                    >
                      Submit Answer
                    </button>
                  ) : (
                    <button className="danger-button" onClick={() => setSubmitOverlayOpen(true)} disabled={submitting}>
                      {submitting ? "Submitting..." : "Submit Test"}
                    </button>
                  )}
                </div>
              </article>
            </section>
          ) : exam.attemptStatus !== "NOT_STARTED" ? (
            <section className="panel">
              <h2>Attempt complete</h2>
              <p className="subtitle">
                {autoSubmitMessageShown
                  ? "Time is complete and the test has been auto submitted."
                  : "This attempt has already been submitted."}
              </p>
            </section>
          ) : null}
          {submitOverlayOpen ? (
            <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="submit-title">
              <div className="confirm-modal">
                <p className="eyebrow">Final submission</p>
                <h2 id="submit-title">Submit this test?</h2>
                <p>
                  This is the final submit. Once submitted, you cannot return back to the test or change your answers.
                </p>
                <div className="button-row">
                  <button className="secondary-button" type="button" onClick={() => setSubmitOverlayOpen(false)}>
                    Review Again
                  </button>
                  <button className="danger-button" type="button" disabled={submitting} onClick={() => submitExam()}>
                    {submitting ? "Submitting..." : "Submit Test"}
                  </button>
                </div>
              </div>
            </div>
          ) : null}
        </>
      )}
    </Layout>
  );
}
