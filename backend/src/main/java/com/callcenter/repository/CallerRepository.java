package com.callcenter.repository;

import com.callcenter.dto.CallerResponse;
import com.callcenter.model.Caller;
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
public class CallerRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<Caller> CALLER_MAPPER = (rs, rowNum) -> new Caller(
            rs.getLong("id"),
            rs.getString("full_name"),
            rs.getString("phone_number"),
            rs.getString("email"),
            rs.getString("notes"),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
    );

    private static final RowMapper<CallerResponse> CALLER_RESPONSE_MAPPER = (rs, rowNum) -> new CallerResponse(
            rs.getLong("id"),
            rs.getString("full_name"),
            rs.getString("phone_number"),
            rs.getString("email"),
            rs.getString("notes"),
            rs.getLong("total_calls"),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
    );

    public CallerRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<CallerResponse> findAll(String search, int page, int size, String sortBy, String sortDir) {
        String orderColumn = switch (sortBy == null ? "" : sortBy) {
            case "fullName" -> "c.full_name";
            case "phoneNumber" -> "c.phone_number";
            default -> "c.created_at";
        };
        String direction = "asc".equalsIgnoreCase(sortDir) ? "ASC" : "DESC";

        StringBuilder sql = new StringBuilder("""
                SELECT c.id, c.full_name, c.phone_number, c.email, c.notes, c.created_at, c.updated_at,
                       COUNT(cl.id) AS total_calls
                FROM callers c
                LEFT JOIN call_logs cl ON cl.caller_id = c.id
                """);

        List<Object> params = new ArrayList<>();
        if (search != null && !search.isBlank()) {
            sql.append(" WHERE (c.full_name LIKE ? OR c.phone_number LIKE ? OR c.email LIKE ?) ");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append(" GROUP BY c.id ORDER BY ").append(orderColumn).append(" ").append(direction);
        sql.append(" LIMIT ? OFFSET ? ");
        params.add(size);
        params.add(page * size);

        return jdbcTemplate.query(sql.toString(), CALLER_RESPONSE_MAPPER, params.toArray());
    }

    public long countAll(String search) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM callers c");
        List<Object> params = new ArrayList<>();
        if (search != null && !search.isBlank()) {
            sql.append(" WHERE (c.full_name LIKE ? OR c.phone_number LIKE ? OR c.email LIKE ?) ");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, params.toArray());
        return count != null ? count : 0L;
    }

    public Optional<Caller> findById(Long id) {
        var list = jdbcTemplate.query(
                "SELECT id, full_name, phone_number, email, notes, created_at, updated_at FROM callers WHERE id = ?",
                CALLER_MAPPER,
                id
        );
        return list.stream().findFirst();
    }

    public long countCallsByCallerId(Long callerId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM call_logs WHERE caller_id = ?",
                Long.class,
                callerId
        );
        return count != null ? count : 0L;
    }

    public boolean existsByPhoneNumber(String phoneNumber, Long excludeId) {
        if (excludeId == null) {
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM callers WHERE phone_number = ?",
                    Integer.class,
                    phoneNumber
            );
            return count != null && count > 0;
        }
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM callers WHERE phone_number = ? AND id <> ?",
                Integer.class,
                phoneNumber,
                excludeId
        );
        return count != null && count > 0;
    }

    public Long create(String fullName, String phoneNumber, String email, String notes) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO callers (full_name, phone_number, email, notes) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, fullName);
            ps.setString(2, phoneNumber);
            ps.setString(3, email);
            ps.setString(4, notes);
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public int update(Long id, String fullName, String phoneNumber, String email, String notes) {
        return jdbcTemplate.update(
                "UPDATE callers SET full_name = ?, phone_number = ?, email = ?, notes = ? WHERE id = ?",
                fullName,
                phoneNumber,
                email,
                notes,
                id
        );
    }

    public int delete(Long id) {
        return jdbcTemplate.update("DELETE FROM callers WHERE id = ?", id);
    }
}
