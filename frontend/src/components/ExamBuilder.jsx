import { useState } from "react";

function createBlankQuestion() {
  return {
    prompt: "",
    type: "SINGLE_CHOICE",
    options: ["", "", "", ""],
    correctAnswer: "",
    maxScore: 5,
  };
}

function createInitialState() {
  return {
    title: "",
    description: "",
    subject: "",
    durationMinutes: 60,
    mode: "PROCTORED",
    status: "PUBLISHED",
    aadhaarAuthenticationRequired: false,
    startsAt: "",
    endsAt: "",
    candidateIds: [],
    questions: [createBlankQuestion()],
  };
}

export default function ExamBuilder({ candidates, onSubmit, isSubmitting }) {
  const [form, setForm] = useState(createInitialState());

  const updateQuestion = (index, patch) => {
    setForm((current) => ({
      ...current,
      questions: current.questions.map((question, questionIndex) =>
        questionIndex === index ? { ...question, ...patch } : question
      ),
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    await onSubmit({
      ...form,
      questions: form.questions.map((question) => ({
        ...question,
        options: question.type === "SUBJECTIVE" || question.type === "SHORT_TEXT" ? [] : question.options.filter(Boolean),
      })),
    });
    setForm(createInitialState());
  };

  return (
    <form className="panel stacked-form" onSubmit={handleSubmit}>
      <div className="panel-heading">
        <h3>Create Exam</h3>
        <p>Build a published or draft exam with optional proctoring and mixed objective or subjective questions.</p>
      </div>

      <div className="grid two-col">
        <label>
          Title
          <input value={form.title} onChange={(event) => setForm({ ...form, title: event.target.value })} required />
        </label>
        <label>
          Subject
          <input value={form.subject} onChange={(event) => setForm({ ...form, subject: event.target.value })} required />
        </label>
        <label>
          Duration (minutes)
          <input
            type="number"
            min="10"
            value={form.durationMinutes}
            onChange={(event) => setForm({ ...form, durationMinutes: Number(event.target.value) })}
            required
          />
        </label>
        <label>
          Mode
          <select value={form.mode} onChange={(event) => setForm({ ...form, mode: event.target.value })}>
            <option value="PROCTORED">Proctored</option>
            <option value="NON_PROCTORED">Non-Proctored</option>
          </select>
        </label>
        <label>
          Status
          <select value={form.status} onChange={(event) => setForm({ ...form, status: event.target.value })}>
            <option value="PUBLISHED">Published</option>
            <option value="DRAFT">Draft</option>
            <option value="CLOSED">Closed</option>
          </select>
        </label>
        <label className="inline-check builder-check">
          <input
            type="checkbox"
            checked={form.aadhaarAuthenticationRequired}
            onChange={(event) => setForm({ ...form, aadhaarAuthenticationRequired: event.target.checked })}
          />
          Aadhaar authentication required
        </label>
        <label>
          Starts At
          <input type="datetime-local" value={form.startsAt} onChange={(event) => setForm({ ...form, startsAt: event.target.value })} required />
        </label>
        <label>
          Ends At
          <input type="datetime-local" value={form.endsAt} onChange={(event) => setForm({ ...form, endsAt: event.target.value })} required />
        </label>
        <label>
          Candidate Access
          <select
            multiple
            value={form.candidateIds.map(String)}
            onChange={(event) =>
              setForm({
                ...form,
                candidateIds: Array.from(event.target.selectedOptions, (option) => Number(option.value)),
              })
            }
          >
            {candidates.map((candidate) => (
              <option key={candidate.id} value={candidate.id}>
                {candidate.fullName}
              </option>
            ))}
          </select>
        </label>
      </div>

      <label>
        Description
        <textarea rows="3" value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} required />
      </label>

      <div className="question-list">
        {form.questions.map((question, index) => (
          <section className="question-card" key={`builder-${index}`}>
            <div className="question-card-header">
              <strong>Question {index + 1}</strong>
              {form.questions.length > 1 ? (
                <button
                  type="button"
                  className="text-button"
                  onClick={() =>
                    setForm((current) => ({
                      ...current,
                      questions: current.questions.filter((_, questionIndex) => questionIndex !== index),
                    }))
                  }
                >
                  Remove
                </button>
              ) : null}
            </div>
            <label>
              Prompt
              <textarea rows="2" value={question.prompt} onChange={(event) => updateQuestion(index, { prompt: event.target.value })} required />
            </label>
            <div className="grid two-col">
              <label>
                Type
                <select value={question.type} onChange={(event) => updateQuestion(index, { type: event.target.value })}>
                  <option value="SINGLE_CHOICE">Single Choice</option>
                  <option value="MULTI_CHOICE">Multi Choice</option>
                  <option value="SHORT_TEXT">Short Text</option>
                  <option value="SUBJECTIVE">Subjective</option>
                </select>
              </label>
              <label>
                Max Score
                <input
                  type="number"
                  min="1"
                  value={question.maxScore}
                  onChange={(event) => updateQuestion(index, { maxScore: Number(event.target.value) })}
                />
              </label>
            </div>
            {question.type === "SINGLE_CHOICE" || question.type === "MULTI_CHOICE" ? (
              <>
                <div className="grid two-col">
                  {question.options.map((option, optionIndex) => (
                    <label key={`question-${index}-option-${optionIndex}`}>
                      Option {optionIndex + 1}
                      <input
                        value={option}
                        onChange={(event) =>
                          updateQuestion(index, {
                            options: question.options.map((value, itemIndex) => (itemIndex === optionIndex ? event.target.value : value)),
                          })
                        }
                      />
                    </label>
                  ))}
                </div>
                <label>
                  Correct Answer
                  <input
                    value={question.correctAnswer}
                    onChange={(event) => updateQuestion(index, { correctAnswer: event.target.value })}
                    placeholder={question.type === "MULTI_CHOICE" ? "Option A,Option B" : "Option A"}
                  />
                </label>
              </>
            ) : null}
          </section>
        ))}
      </div>

      <div className="button-row">
        <button
          type="button"
          className="secondary-button"
          onClick={() =>
            setForm((current) => ({
              ...current,
              questions: [...current.questions, createBlankQuestion()],
            }))
          }
        >
          Add Question
        </button>
        <button type="submit" className="primary-button" disabled={isSubmitting}>
          {isSubmitting ? "Saving..." : "Save Exam"}
        </button>
      </div>
    </form>
  );
}
