# System Architecture

## Layered Backend Design
1. **Controller Layer (`com.callcenter.controller`):** Exposes RESTful JSON endpoints, validates DTOs with Jakarta Bean Validation (`@Valid`), and delegates to services.
2. **Security Layer (`com.callcenter.security`):** Enforces session-based authentication, BCrypt password verification, and role-based access control (`ROLE_ADMIN`, `ROLE_AGENT`).
3. **Service Layer (`com.callcenter.service`):** Owns business rules, `@Transactional` boundaries, and lock coordination for call assignment.
4. **Queue Layer (`com.callcenter.queue`):** `CallFifoQueue` maintains strict FIFO ordering of waiting call IDs in memory with `CallQueueRecovery` restoring state from MySQL on startup.
5. **Repository Layer (`com.callcenter.repository`):** Uses Spring `JdbcTemplate` with parameterized SQL and `RowMapper`s—zero JPA/Hibernate.
6. **Database (`MySQL 8.x`):** Normalized 5-table relational schema (`users`, `callers`, `agents`, `call_logs`, `feedback`).

## Frontend Architecture
- Served via Spring Boot static resources (`frontend/`) for same-origin session cookies.
- Centralized `frontend/js/api.js` wraps `fetch` with `credentials: 'include'`, loading states, and unified handling of `400`, `401`, `403`, `404`, `409`, `500`, and network errors.
- Shared `frontend/js/layout.js` renders the accessible sidebar, topbar, confirmation dialog, and live alert region across all pages.
