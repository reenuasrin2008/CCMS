# Database Setup Guide (`call_center_db`)

## Prerequisites
- MySQL 8.x server running locally or remotely.

## Initialization
Run the schema and demonstration seed scripts:

```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/seed.sql
```

## Demonstration Accounts
`seed.sql` inserts demonstration accounts for testing:
- **Admin:** `admin`
- **Agents:** `agent.maya`, `agent.liam`, `agent.priya`

> Note: Passwords are stored exclusively as BCrypt hashes in the `users` table. See the project `README.md` for demo login credentials and environment variable configuration (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
