package com.callcenter.repository;

import com.callcenter.dto.CallResponse;
import com.callcenter.model.CallLog;
import com.callcenter.model.CallStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class CallLogRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<CallLog> CALL_LOG_MAPPER = (rs, rowNum) -> {
        Timestamp started = rs.getTimestamp("started_at");
        Timestamp ended = rs.getTimestamp("ended_at");
        return new CallLog(
                rs.getLong("id"),
                rs.getLong("caller_id"),
                rs.getObject("agent_id", Long.class),
                rs.getString("subject"),
                rs.getString("notes"),
                CallStatus.valueOf(rs.getString("status")),
                rs.getTimestamp("queued_at").toInstant(),
                started != null ? started.toInstant() : null,
                ended != null ? ended.toInstant() : null,
                rs.getObject("duration_seconds", Integer.class),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        );
    };

    private static final RowMapper<CallResponse> CALL_RESPONSE_MAPPER = (rs, rowNum) -> {
        Timestamp started = rs.getTimestamp("started_at");
        Timestamp ended = rs.getTimestamp("ended_at");
        return new CallResponse(
                rs.getLong("id"),
                rs.getLong("caller_id"),
                rs.getString("caller_name"),
                rs.getString("caller_phone"),
                rs.getObject("agent_id", Long.class),
                rs.getString("agent_name"),
                rs.getString("agent_code"),
                rs.getString("subject"),
                rs.getString("notes"),
                CallStatus.valueOf(rs.getString("status")),
                rs.getTimestamp("queued_at").toInstant(),
                started != null ? started.toInstant() : null,
                ended != null ? ended.toInstant() : null,
                rs.getObject("duration_seconds", Integer.class),
                rs.getObject("feedback_id", Long.class) != null,
                rs.getObject("feedback_rating", Integer.class),
                rs.getTimestamp("created_at").toInstant()
        );
    };

    private static final String BASE_SELECT = """
            SELECT cl.id, cl.caller_id, c.full_name AS caller_name, c.phone_number AS caller_phone,
                   cl.agent_id, a.full_name AS agent_name, a.agent_code AS agent_code,
                   cl.subject, cl.notes, cl.status, cl.queued_at, cl.started_at, cl.ended_at,
                   cl.duration_seconds, cl.created_at,
                   f.id AS feedback_id, f.rating AS feedback_rating
            FROM call_logs cl
            JOIN callers c ON c.id = cl.caller_id
            LEFT JOIN agents a ON a.id = cl.agent_id
            LEFT JOIN feedback f ON f.call_id = cl.id
            """;

    public CallLogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<CallResponse> findAll(String search, CallStatus status, Long callerId, Long agentId,
                                      Instant from, Instant to, int page, int size) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, search, status, callerId, agentId, from, to);
        sql.append(" ORDER BY cl.created_at DESC, cl.id DESC LIMIT ? OFFSET ? ");
        params.add(size);
        params.add(page * size);
        return jdbcTemplate.query(sql.toString(), CALL_RESPONSE_MAPPER, params.toArray());
    }

    public long countAll(String search, CallStatus status, Long callerId, Long agentId, Instant from, Instant to) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*)
                FROM call_logs cl
                JOIN callers c ON c.id = cl.caller_id
                LEFT JOIN agents a ON a.id = cl.agent_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, search, status, callerId, agentId, from, to);
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, params.toArray());
        return count != null ? count : 0L;
    }

    private void appendFilters(StringBuilder sql, List<Object> params, String search, CallStatus status,
                               Long callerId, Long agentId, Instant from, Instant to) {
        if (search != null && !search.isBlank()) {
            sql.append(" AND (cl.subject LIKE ? OR c.full_name LIKE ? OR c.phone_number LIKE ? OR a.full_name LIKE ?) ");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (status != null) {
            sql.append(" AND cl.status = ? ");
            params.add(status.name());
        }
        if (callerId != null) {
            sql.append(" AND cl.caller_id = ? ");
            params.add(callerId);
        }
        if (agentId != null) {
            sql.append(" AND cl.agent_id = ? ");
            params.add(agentId);
        }
        if (from != null) {
            sql.append(" AND cl.created_at >= ? ");
            params.add(Timestamp.from(from));
        }
        if (to != null) {
            sql.append(" AND cl.created_at <= ? ");
            params.add(Timestamp.from(to));
        }
    }

    public Optional<CallLog> findById(Long id) {
        var list = jdbcTemplate.query(
                "SELECT id, caller_id, agent_id, subject, notes, status, queued_at, started_at, ended_at, duration_seconds, created_at, updated_at " +
                        "FROM call_logs WHERE id = ?",
                CALL_LOG_MAPPER,
                id
        );
        return list.stream().findFirst();
    }

    public Optional<CallResponse> findResponseById(Long id) {
        var list = jdbcTemplate.query(BASE_SELECT + " WHERE cl.id = ?", CALL_RESPONSE_MAPPER, id);
        return list.stream().findFirst();
    }

    public List<Long> findWaitingCallIdsOrderedFifo() {
        return jdbcTemplate.queryForList(
                "SELECT id FROM call_logs WHERE status = 'WAITING' ORDER BY queued_at ASC, id ASC",
                Long.class
        );
    }

    public List<CallResponse> findCompletedCallsWithoutFeedback() {
        return jdbcTemplate.query(
                BASE_SELECT + " WHERE cl.status = 'COMPLETED' AND f.id IS NULL ORDER BY cl.ended_at DESC",
                CALL_RESPONSE_MAPPER
        );
    }

    public Long createWaitingCall(Long callerId, String subject, String notes) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO call_logs (caller_id, subject, notes, status, queued_at) VALUES (?, ?, ?, 'WAITING', CURRENT_TIMESTAMP)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, callerId);
            ps.setString(2, subject);
            ps.setString(3, notes);
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public int assignToAgent(Long callId, Long agentId) {
        return jdbcTemplate.update(
                "UPDATE call_logs SET agent_id = ?, status = 'ONGOING', started_at = CURRENT_TIMESTAMP WHERE id = ? AND status = 'WAITING'",
                agentId, callId
        );
    }

    public int completeCall(Long callId, int durationSeconds, String notes) {
        if (notes != null) {
            return jdbcTemplate.update(
                    "UPDATE call_logs SET status = 'COMPLETED', ended_at = CURRENT_TIMESTAMP, duration_seconds = ?, notes = ? WHERE id = ? AND status = 'ONGOING'",
                    durationSeconds, notes, callId
            );
        }
        return jdbcTemplate.update(
                "UPDATE call_logs SET status = 'COMPLETED', ended_at = CURRENT_TIMESTAMP, duration_seconds = ? WHERE id = ? AND status = 'ONGOING'",
                durationSeconds, callId
        );
    }

    public int cancelCall(Long callId, String notes) {
        if (notes != null) {
            return jdbcTemplate.update(
                    "UPDATE call_logs SET status = 'CANCELLED', ended_at = CURRENT_TIMESTAMP, notes = ? WHERE id = ? AND status IN ('WAITING', 'ONGOING')",
                    notes, callId
            );
        }
        return jdbcTemplate.update(
                "UPDATE call_logs SET status = 'CANCELLED', ended_at = CURRENT_TIMESTAMP WHERE id = ? AND status IN ('WAITING', 'ONGOING')",
                callId
        );
    }
}
