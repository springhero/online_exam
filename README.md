# Online Examination Platform

Full-stack online examination system with:

- React frontend
- Spring Boot backend
- PostgreSQL database
- Optional proctoring mode
- Non-proctored mode
- Candidate exam delivery
- Admin exam creation
- Evaluator scoring for subjective answers
- Proctor monitoring feed

## Included workflows

- Candidate registration and login
- Role-based login for admin, candidate, evaluator, and proctor
- Exam publishing with question authoring and candidate assignment
- Candidate exam start, answer autosave, and submission
- Automatic scoring for objective questions
- Manual evaluation for descriptive answers
- Proctoring event capture for tab-switch, fullscreen exit, heartbeat, and camera access failure
- Anonymous candidate code in evaluation and proctor views
- Dashboard metrics for live operations

## Demo accounts

- `admin@onlineexam.local` / `Password@123`
- `candidate@onlineexam.local` / `Password@123`
- `evaluator@onlineexam.local` / `Password@123`
- `proctor@onlineexam.local` / `Password@123`

## Run with Docker

```bash
docker compose up --build
```

Apps:

- Frontend: `http://localhost:5173`
- Backend: `http://localhost:8080`
- Health check: `http://localhost:8080/api/health`

## Run locally without Docker

### Backend

Requirements:

- Java 17+
- Maven 3.9+
- PostgreSQL 16+

```bash
cd backend
mvn spring-boot:run
```

### Frontend

Requirements:

- Node 20+

```bash
cd frontend
npm install
npm run dev
```

## Important implementation note

The proctoring flow in this project is client-side monitoring, not AI invigilation. It records browser/session events and optional webcam availability to support monitored exam operations without external ML services.
