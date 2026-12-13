# Database Schema Documentation (`call_center_db`)

## Tables
1. **`users`**: Authentication accounts (`id`, `username` UNIQUE, `email` UNIQUE, `password_hash`, `role` ENUM, `full_name`, `enabled`, timestamps).
2. **`callers`**: Customer directory (`id`, `full_name`, `phone_number` UNIQUE, `email`, `notes`, timestamps).
3. **`agents`**: Support agents (`id`, `user_id` UNIQUE FK -> `users.id`, `agent_code` UNIQUE, `full_name`, `email` UNIQUE, `phone_number`, `availability` ENUM, timestamps).
4. **`call_logs`**: Incoming & historical calls (`id`, `caller_id` FK, `agent_id` FK nullable, `subject`, `notes`, `status` ENUM, `queued_at`, `started_at`, `ended_at`, `duration_seconds`, timestamps).
5. **`feedback`**: Post-call ratings (`id`, `call_id` UNIQUE FK -> `call_logs.id`, `rating` CHECK 1..5, `comments`, `created_at`).

## Integrity & Constraints
- `callers.phone_number` is `UNIQUE` to prevent duplicate customer entries.
- `call_logs` uses `ON DELETE RESTRICT` for `caller_id` and `agent_id` so historical records cannot be orphaned.
- `feedback.call_id` is `UNIQUE` so each completed call can receive at most one feedback entry.
