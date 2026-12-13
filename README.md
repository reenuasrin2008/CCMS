# Call Center Management System (CCMS)

A full-stack enterprise Call Center Management System built with **Java 21**, **Spring Boot 3.x**, **Spring JDBC (`JdbcTemplate`)**, **Spring Security**, **MySQL 8.x**, **Bootstrap 5**, **Chart.js**, and a **custom thread-safe Java FIFO Queue**.

## Key Features
- **Authentication & RBAC:** Session-based Spring Security with BCrypt password hashing (`ADMIN` and `AGENT` roles).
- **Caller Management:** Full CRUD, search, sorting, pagination, duplicate phone prevention, and call history view.
- **Agent Management:** Agent registration, availability tracking (`AVAILABLE`, `BUSY`, `OFFLINE`), atomic concurrency protection, and performance metrics.
- **Custom FIFO Call Queue:** Hand-crafted doubly-linked `CallFifoQueue` (`enqueue`, `dequeue`, `peek`, `isEmpty`, `size`, `remove`) synchronized with MySQL and automatic startup recovery.
- **Call Logs & Feedback:** End-to-end call lifecycle (`WAITING` → `ONGOING` → `COMPLETED` / `CANCELLED`), automatic duration calculation, and 1–5 star customer feedback.
- **Dashboard & Reports:** Real-time KPIs and Chart.js visualizations backed by live MySQL aggregations.
- **WCAG 2.2 AA Accessibility:** Semantic landmarks, keyboard navigation, visible focus rings, screen-reader live regions, and `prefers-reduced-motion` support.

## Technology Stack
- **Backend:** Java 21, Spring Boot 3.3.5, Spring Web, Spring JDBC (`JdbcTemplate`), Spring Validation, Spring Security, Maven
- **Database:** MySQL 8.x (`call_center_db`)
- **Frontend:** HTML5, CSS3, Bootstrap 5, ES6+ JavaScript, Fetch API, Chart.js

## Setup & Installation

### 1. Initialize MySQL Database
```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/seed.sql
```

### 2. Configure Environment Variables
```bash
export DB_URL="jdbc:mysql://localhost:3306/call_center_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="root"
export DB_PASSWORD="your_mysql_password"
```

### 3. Build and Run the Backend
```bash
cd backend
mvn spring-boot:run
```
Open `http://localhost:8080/login.html` in your browser.

### Demonstration Credentials (Seed Data)
- **Admin:** `admin` / `Admin@123`
- **Agent:** `agent.maya` / `Agent@123`

## Running Tests
```bash
cd backend
mvn test
```

## Documentation
- [System Architecture](docs/architecture.md)
- [Database Schema](docs/database-schema.md)
- [REST API Specification](docs/api-spec.md)
- [Custom FIFO Queue Design](docs/queue-design.md)
- [UML Diagrams](docs/uml-diagrams.md)
