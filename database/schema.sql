-- Call Center Management System (CCMS)
-- MySQL 8.x Database Schema
-- Database: call_center_db

CREATE DATABASE IF NOT EXISTS call_center_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE call_center_db;

-- 1. Users table (Authentication & Role-Based Authorization)
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'AGENT') NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_role (role)
) ENGINE=InnoDB;

-- 2. Callers table (Customer Directory)
CREATE TABLE IF NOT EXISTS callers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    phone_number VARCHAR(20) NOT NULL UNIQUE,
    email VARCHAR(120) NULL,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_callers_full_name (full_name),
    INDEX idx_callers_created_at (created_at)
) ENGINE=InnoDB;

-- 3. Agents table (Call Center Agents & Availability)
CREATE TABLE IF NOT EXISTS agents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL UNIQUE,
    agent_code VARCHAR(20) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    phone_number VARCHAR(20) NOT NULL,
    availability ENUM('AVAILABLE', 'BUSY', 'OFFLINE') NOT NULL DEFAULT 'OFFLINE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_agents_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_agents_availability (availability),
    INDEX idx_agents_full_name (full_name)
) ENGINE=InnoDB;

-- 4. Call Logs table (Incoming Calls, Queue Source of Truth, & Call History)
CREATE TABLE IF NOT EXISTS call_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    caller_id BIGINT NOT NULL,
    agent_id BIGINT NULL,
    subject VARCHAR(150) NOT NULL,
    notes TEXT NULL,
    status ENUM('WAITING', 'ONGOING', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'WAITING',
    queued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    started_at TIMESTAMP NULL,
    ended_at TIMESTAMP NULL,
    duration_seconds INT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_call_logs_caller FOREIGN KEY (caller_id) REFERENCES callers(id) ON DELETE RESTRICT,
    CONSTRAINT fk_call_logs_agent FOREIGN KEY (agent_id) REFERENCES agents(id) ON DELETE RESTRICT,
    INDEX idx_call_logs_status_queued (status, queued_at),
    INDEX idx_call_logs_caller (caller_id),
    INDEX idx_call_logs_agent (agent_id),
    INDEX idx_call_logs_created (created_at)
) ENGINE=InnoDB;

-- 5. Feedback table (Customer Satisfaction Ratings & Comments)
CREATE TABLE IF NOT EXISTS feedback (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    call_id BIGINT NOT NULL UNIQUE,
    rating TINYINT NOT NULL,
    comments VARCHAR(1000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_feedback_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT fk_feedback_call FOREIGN KEY (call_id) REFERENCES call_logs(id) ON DELETE CASCADE,
    INDEX idx_feedback_rating (rating),
    INDEX idx_feedback_created (created_at)
) ENGINE=InnoDB;
