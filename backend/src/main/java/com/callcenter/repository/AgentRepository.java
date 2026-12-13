package com.callcenter.repository;

import com.callcenter.dto.AgentResponse;
import com.callcenter.model.Agent;
import com.callcenter.model.Availability;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class AgentRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<Agent> AGENT_MAPPER = (rs, rowNum) -> new Agent(
            rs.getLong("id"),
            rs.getObject("user_id", Long.class),
            rs.getString("agent_code"),
            rs.getString("full_name"),
            rs.getString("email"),
            rs.getString("phone_number"),
            Availability.valueOf(rs.getString("availability")),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
    );

    private static final RowMapper<AgentResponse> AGENT_RESPONSE_MAPPER = (rs, rowNum) -> {
        Double avgDur = rs.getObject("avg_duration") != null ? rs.getDouble("avg_duration") : null;
        return new AgentResponse(
                rs.getLong("id"),
                rs.getObject("user_id", Long.class),
                rs.getString("agent_code"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("phone_number"),
                Availability.valueOf(rs.getString("availability")),
                rs.getObject("active_call_id", Long.class),
                rs.getString("active_caller_name"),
                rs.getLong("completed_calls"),
                avgDur,
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant()
        );
    };

    public AgentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<AgentResponse> findAll(String search, Availability availability, int page, int size) {
        StringBuilder sql = new StringBuilder("""
                SELECT a.id, a.user_id, a.agent_code, a.full_name, a.email, a.phone_number,
                       a.availability, a.created_at, a.updated_at,
                       (SELECT cl.id FROM call_logs cl WHERE cl.agent_id = a.id AND cl.status = 'ONGOING' LIMIT 1) AS active_call_id,
                       (SELECT c.full_name FROM call_logs cl JOIN callers c ON c.id = cl.caller_id
                        WHERE cl.agent_id = a.id AND cl.status = 'ONGOING' LIMIT 1) AS active_caller_name,
                       (SELECT COUNT(*) FROM call_logs cl WHERE cl.agent_id = a.id AND cl.status = 'COMPLETED') AS completed_calls,
                       (SELECT AVG(cl.duration_seconds) FROM call_logs cl WHERE cl.agent_id = a.id AND cl.status = 'COMPLETED') AS avg_duration
                FROM agents a
                WHERE 1=1
                """);

        List<Object> params = new ArrayList<>();
        if (search != null && !search.isBlank()) {
            sql.append(" AND (a.full_name LIKE ? OR a.agent_code LIKE ? OR a.email LIKE ?) ");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (availability != null) {
            sql.append(" AND a.availability = ? ");
            params.add(availability.name());
        }
        sql.append(" ORDER BY a.full_name ASC LIMIT ? OFFSET ? ");
        params.add(size);
        params.add(page * size);

        return jdbcTemplate.query(sql.toString(), AGENT_RESPONSE_MAPPER, params.toArray());
    }

    public long countAll(String search, Availability availability) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM agents a WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (search != null && !search.isBlank()) {
            sql.append(" AND (a.full_name LIKE ? OR a.agent_code LIKE ? OR a.email LIKE ?) ");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (availability != null) {
            sql.append(" AND a.availability = ? ");
            params.add(availability.name());
        }
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, params.toArray());
        return count != null ? count : 0L;
    }

    public Optional<Agent> findById(Long id) {
        var list = jdbcTemplate.query(
                "SELECT id, user_id, agent_code, full_name, email, phone_number, availability, created_at, updated_at FROM agents WHERE id = ?",
                AGENT_MAPPER,
                id
        );
        return list.stream().findFirst();
    }

    public Optional<AgentResponse> findResponseById(Long id) {
        var list = jdbcTemplate.query("""
                SELECT a.id, a.user_id, a.agent_code, a.full_name, a.email, a.phone_number,
                       a.availability, a.created_at, a.updated_at,
                       (SELECT cl.id FROM call_logs cl WHERE cl.agent_id = a.id AND cl.status = 'ONGOING' LIMIT 1) AS active_call_id,
                       (SELECT c.full_name FROM call_logs cl JOIN callers c ON c.id = cl.caller_id
                        WHERE cl.agent_id = a.id AND cl.status = 'ONGOING' LIMIT 1) AS active_caller_name,
                       (SELECT COUNT(*) FROM call_logs cl WHERE cl.agent_id = a.id AND cl.status = 'COMPLETED') AS completed_calls,
                       (SELECT AVG(cl.duration_seconds) FROM call_logs cl WHERE cl.agent_id = a.id AND cl.status = 'COMPLETED') AS avg_duration
                FROM agents a
                WHERE a.id = ?
                """, AGENT_RESPONSE_MAPPER, id);
        return list.stream().findFirst();
    }

    public boolean existsByAgentCode(String agentCode, Long excludeId) {
        if (excludeId == null) {
            Integer c = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM agents WHERE agent_code = ?", Integer.class, agentCode);
            return c != null && c > 0;
        }
        Integer c = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM agents WHERE agent_code = ? AND id <> ?", Integer.class, agentCode, excludeId);
        return c != null && c > 0;
    }

    public boolean existsByEmail(String email, Long excludeId) {
        if (excludeId == null) {
            Integer c = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM agents WHERE email = ?", Integer.class, email);
            return c != null && c > 0;
        }
        Integer c = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM agents WHERE email = ? AND id <> ?", Integer.class, email, excludeId);
        return c != null && c > 0;
    }

    public long countCallsByAgentId(Long agentId) {
        Long c = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM call_logs WHERE agent_id = ?", Long.class, agentId);
        return c != null ? c : 0L;
    }

    public boolean hasOngoingCall(Long agentId) {
        Integer c = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM call_logs WHERE agent_id = ? AND status = 'ONGOING'",
                Integer.class,
                agentId
        );
        return c != null && c > 0;
    }

    public Long create(String agentCode, String fullName, String email, String phoneNumber, Availability availability) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO agents (agent_code, full_name, email, phone_number, availability) VALUES (?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, agentCode);
            ps.setString(2, fullName);
            ps.setString(3, email);
            ps.setString(4, phoneNumber);
            ps.setString(5, availability.name());
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public int update(Long id, String agentCode, String fullName, String email, String phoneNumber) {
        return jdbcTemplate.update(
                "UPDATE agents SET agent_code = ?, full_name = ?, email = ?, phone_number = ? WHERE id = ?",
                agentCode, fullName, email, phoneNumber, id
        );
    }

    public int updateAvailability(Long id, Availability availability) {
        return jdbcTemplate.update(
                "UPDATE agents SET availability = ? WHERE id = ?",
                availability.name(), id
        );
    }

    /**
     * Atomically transitions a specific agent from AVAILABLE to BUSY.
     * Returns true only if the agent was AVAILABLE and this transaction claimed them.
     */
    public boolean claimAgentIfAvailable(Long agentId) {
        int updated = jdbcTemplate.update(
                "UPDATE agents SET availability = 'BUSY' WHERE id = ? AND availability = 'AVAILABLE'",
                agentId
        );
        return updated == 1;
    }

    /**
     * Locks and returns the first AVAILABLE agent (ordered by id) within an active transaction.
     */
    public Optional<Agent> findFirstAvailableForUpdate() {
        var list = jdbcTemplate.query(
                "SELECT id, user_id, agent_code, full_name, email, phone_number, availability, created_at, updated_at " +
                        "FROM agents WHERE availability = 'AVAILABLE' ORDER BY id ASC LIMIT 1 FOR UPDATE",
                AGENT_MAPPER
        );
        return list.stream().findFirst();
    }

    public int delete(Long id) {
        return jdbcTemplate.update("DELETE FROM agents WHERE id = ?", id);
    }
}
