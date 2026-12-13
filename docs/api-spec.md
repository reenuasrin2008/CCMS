# REST API Specification

All endpoints return JSON. Validation and domain errors use:
```json
{
  "timestamp": "2026-12-13T16:30:00Z",
  "status": 400,
  "error": "Validation Failed",
  "message": "Please correct the highlighted fields and try again.",
  "fieldErrors": { "phoneNumber": "Phone number is required." },
  "path": "/api/callers"
}
```

## Endpoints
- **Auth:** `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`, `POST /api/auth/change-password`
- **Callers:** `GET /api/callers`, `GET /api/callers/{id}`, `GET /api/callers/{id}/calls`, `POST /api/callers`, `PUT /api/callers/{id}`, `DELETE /api/callers/{id}`
- **Agents:** `GET /api/agents`, `GET /api/agents/{id}`, `GET /api/agents/{id}/calls`, `POST /api/agents` (ADMIN), `PUT /api/agents/{id}` (ADMIN), `PATCH /api/agents/{id}/availability`, `DELETE /api/agents/{id}` (ADMIN)
- **Queue:** `GET /api/queue`, `GET /api/queue/next`, `POST /api/queue/enqueue`, `POST /api/queue/assign-next`
- **Calls:** `GET /api/calls`, `GET /api/calls/{id}`, `GET /api/calls/eligible-for-feedback`, `POST /api/calls`, `PATCH /api/calls/{id}/complete`, `PATCH /api/calls/{id}/cancel`
- **Feedback:** `GET /api/feedback`, `GET /api/feedback/{id}`, `GET /api/feedback/summary`, `POST /api/feedback`
- **Dashboard & Reports:** `GET /api/dashboard/summary`, `GET /api/dashboard/call-volume`, `GET /api/dashboard/agent-performance`, `GET /api/dashboard/satisfaction`, `GET /api/reports/daily`, `GET /api/reports/weekly`, `GET /api/reports/monthly`
