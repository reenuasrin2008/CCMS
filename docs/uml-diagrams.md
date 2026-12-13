# UML Diagrams

## 1. System Architecture Diagram
```mermaid
flowchart LR
  UI["Frontend (HTML5 / Bootstrap 5 / Fetch API / Chart.js)"] --> SEC["Spring Security (Session + RBAC)"]
  SEC --> CTRL["REST Controllers"]
  CTRL --> SVC["Service Layer (@Transactional)"]
  SVC --> Q["Custom CallFifoQueue (FIFO)"]
  SVC --> REPO["JdbcTemplate Repositories"]
  REPO --> DB[("MySQL 8.x: call_center_db")]
```

## 2. Entity-Relationship (ER) Diagram
```mermaid
erDiagram
  USERS ||--o| AGENTS : "links account"
  CALLERS ||--o{ CALL_LOGS : "places"
  AGENTS ||--o{ CALL_LOGS : "handles"
  CALL_LOGS ||--o| FEEDBACK : "receives"
```

## 3. Use Case Diagram
```mermaid
flowchart TB
  Admin["Administrator"]
  Agent["Call Center Agent"]
  Admin --> UC1["Manage Callers & Agents"]
  Admin --> UC2["View Reports & Analytics"]
  Agent --> UC3["Update Availability"]
  Agent --> UC4["Handle & Complete Calls"]
  Admin --> UC5["Manage FIFO Call Queue"]
  Agent --> UC5
  Admin --> UC6["Record Customer Feedback"]
```

## 4. Call Queue & Assignment Sequence Diagram
```mermaid
sequenceDiagram
  participant UI as Frontend
  participant API as QueueController
  participant SVC as CallQueueService
  participant Q as CallFifoQueue
  participant DB as MySQL

  UI->>API: POST /api/queue/enqueue
  API->>SVC: enqueueIncomingCall(req)
  SVC->>DB: INSERT call_logs (status='WAITING')
  SVC->>Q: enqueue(callId)
  SVC->>DB: SELECT available agent FOR UPDATE
  alt Agent Available
    SVC->>Q: dequeue()
    SVC->>DB: UPDATE agent='BUSY', call='ONGOING'
  else No Agent Available
    Note over Q,DB: Call remains WAITING in FIFO order
  end
  SVC-->>UI: CallResponse
```

## 5. Core Class Diagram
```mermaid
classDiagram
  class CallFifoQueue {
    -Node head
    -Node tail
    -Map~Long, Node~ nodeIndex
    -ReentrantLock lock
    +enqueue(Long callId) boolean
    +dequeue() Optional~Long~
    +peek() Optional~Long~
    +isEmpty() boolean
    +size() int
    +remove(Long callId) boolean
  }
  class CallQueueService {
    +enqueueIncomingCall(CallRequest) CallResponse
    +assignNextCall(Long agentId) Optional~CallResponse~
    +completeCall(Long callId, String notes) CallResponse
    +cancelCall(Long callId, String notes) CallResponse
  }
  CallQueueService --> CallFifoQueue
```
