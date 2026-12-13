# Custom FIFO Queue Implementation (`CallFifoQueue`)

## Data Structure
`com.callcenter.queue.CallFifoQueue` is a custom, thread-safe doubly-linked FIFO queue:
- `head`: oldest waiting call (`dequeue()` / `peek()` target)
- `tail`: newest waiting call (`enqueue()` target)
- `nodeIndex` (`HashMap<Long, Node>`): enables $O(1)$ duplicate detection and $O(1)$ removal on cancellation
- `ReentrantLock`: guarantees mutual exclusion across all queue operations

## Interaction with MySQL
1. **Enqueue:** `CallQueueService.enqueueIncomingCall()` inserts a `WAITING` row into `call_logs` first, then calls `callFifoQueue.enqueue(callId)`. If an `AVAILABLE` agent exists and `autoAssign` is enabled, it immediately dequeues and assigns the call.
2. **Assign:** `assignmentLock` + `SELECT ... FOR UPDATE` + atomic `UPDATE agents SET availability = 'BUSY' WHERE id = ? AND availability = 'AVAILABLE'` prevents two concurrent requests from assigning the same agent.
3. **Complete:** Marks call `COMPLETED`, computes `duration_seconds`, sets agent back to `AVAILABLE`, and immediately triggers `tryAssignNextInternal()` for the next waiting call.
4. **Restart Recovery:** `CallQueueRecovery` listens for `ApplicationReadyEvent`, queries `SELECT id FROM call_logs WHERE status = 'WAITING' ORDER BY queued_at ASC, id ASC`, and rebuilds the FIFO queue.
