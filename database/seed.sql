-- ============================================================================
-- DEMONSTRATION SEED DATA ONLY (For academic/demo purposes)
-- Database: call_center_db
-- ============================================================================

USE call_center_db;

-- Demo Users (BCrypt hashes for:
--   admin       -> Admin@123
--   agent.maya  -> Agent@123
--   agent.liam  -> Agent@123
--   agent.priya -> Agent@123
-- )
INSERT INTO users (id, username, email, password_hash, role, full_name, enabled) VALUES
(1, 'admin', 'admin@ccms.demo', '$2a$10$jFGVb5O5QIfRmzqq4cR9I.cy8kbe./1Xna9ZSOo9F8J0rz/iTT0Vy', 'ADMIN', 'Alex Mercer (Demo Admin)', TRUE),
(2, 'agent.maya', 'maya.lin@ccms.demo', '$2a$10$7U0cUmyG/bVzk.tAArhivecVXq9hyHFgetbeWW2iiYs820Z.JXPhW', 'AGENT', 'Maya Lin', TRUE),
(3, 'agent.liam', 'liam.ortiz@ccms.demo', '$2a$10$7U0cUmyG/bVzk.tAArhivecVXq9hyHFgetbeWW2iiYs820Z.JXPhW', 'AGENT', 'Liam Ortiz', TRUE),
(4, 'agent.priya', 'priya.nair@ccms.demo', '$2a$10$7U0cUmyG/bVzk.tAArhivecVXq9hyHFgetbeWW2iiYs820Z.JXPhW', 'AGENT', 'Priya Nair', TRUE)
ON DUPLICATE KEY UPDATE password_hash = VALUES(password_hash);

-- Demo Agents
INSERT INTO agents (id, user_id, agent_code, full_name, email, phone_number, availability) VALUES
(1, 2, 'AGT-101', 'Maya Lin', 'maya.lin@ccms.demo', '+1-555-0101', 'AVAILABLE'),
(2, 3, 'AGT-102', 'Liam Ortiz', 'liam.ortiz@ccms.demo', '+1-555-0102', 'BUSY'),
(3, 4, 'AGT-103', 'Priya Nair', 'priya.nair@ccms.demo', '+1-555-0103', 'AVAILABLE'),
(4, NULL, 'AGT-104', 'Noah Bennett', 'noah.bennett@ccms.demo', '+1-555-0104', 'OFFLINE')
ON DUPLICATE KEY UPDATE agent_code = VALUES(agent_code);

-- Demo Callers
INSERT INTO callers (id, full_name, phone_number, email, notes) VALUES
(1, 'Elena Rostova', '+1-555-2001', 'elena.rostova@example.com', 'Enterprise billing contact'),
(2, 'Marcus Vance', '+1-555-2002', 'marcus.vance@example.com', 'Priority hardware support'),
(3, 'Sophia Chen', '+1-555-2003', 'sophia.chen@example.com', 'Account onboarding inquiry'),
(4, 'Daniel Kim', '+1-555-2004', 'daniel.kim@example.com', 'Subscription renewal'),
(5, 'Hannah Brooks', '+1-555-2005', 'hannah.brooks@example.com', 'API integration question')
ON DUPLICATE KEY UPDATE phone_number = VALUES(phone_number);

-- Demo Call Logs (includes COMPLETED, ONGOING, WAITING, CANCELLED)
INSERT INTO call_logs (id, caller_id, agent_id, subject, notes, status, queued_at, started_at, ended_at, duration_seconds) VALUES
(1, 1, 1, 'Invoice discrepancy for Q4', 'Resolved billing adjustment and sent updated PDF.', 'COMPLETED', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY) + INTERVAL 45 SECOND, DATE_SUB(NOW(), INTERVAL 3 DAY) + INTERVAL 420 SECOND, 375),
(2, 2, 3, 'Router firmware update failure', 'Guided caller through recovery steps.', 'COMPLETED', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 30 SECOND, DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 540 SECOND, 510),
(3, 3, 1, 'Two-factor authentication reset', 'Verified identity and reset MFA token.', 'COMPLETED', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY) + INTERVAL 60 SECOND, DATE_SUB(NOW(), INTERVAL 1 DAY) + INTERVAL 300 SECOND, 240),
(4, 4, NULL, 'Plan downgrade inquiry', 'Caller disconnected before agent pickup.', 'CANCELLED', DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, DATE_SUB(NOW(), INTERVAL 1 DAY) + INTERVAL 120 SECOND, NULL),
(5, 5, 2, 'Webhook signature verification', 'Currently troubleshooting HMAC header.', 'ONGOING', DATE_SUB(NOW(), INTERVAL 15 MINUTE), DATE_SUB(NOW(), INTERVAL 12 MINUTE), NULL, NULL),
(6, 1, NULL, 'Add additional seat licenses', 'Waiting in FIFO queue.', 'WAITING', DATE_SUB(NOW(), INTERVAL 6 MINUTE), NULL, NULL, NULL),
(7, 3, NULL, 'Export annual usage report', 'Waiting in FIFO queue.', 'WAITING', DATE_SUB(NOW(), INTERVAL 3 MINUTE), NULL, NULL, NULL)
ON DUPLICATE KEY UPDATE subject = VALUES(subject);

-- Demo Feedback
INSERT INTO feedback (id, call_id, rating, comments) VALUES
(1, 1, 5, 'Very clear explanation and fast billing resolution.'),
(2, 2, 4, 'Helpful support, though firmware recovery took a few minutes.'),
(3, 3, 5, 'Quick and courteous MFA reset.')
ON DUPLICATE KEY UPDATE rating = VALUES(rating);
