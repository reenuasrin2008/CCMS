package com.callcenter.repository;

import com.callcenter.dto.FeedbackResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class FeedbackRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final String BASE_SELECT = """
            SELECT f.id, f.call_id, cl.subject AS call_subject,
                   cl.caller_id, c.full_name AS caller_name,
                   cl.agent_id, a.full_name AS agent_name,
                   f.rating, f.comments, f.created_at
            FROM feedback f
            JOIN call_logs cl ON cl.id = f.call_id
            JOIN callers c ON c.id = cl.caller_id
            LEFT JOIN agents a ON a.id = cl.agent_id
            """;

    private static final RowMapper<FeedbackResponse> FEEDBACK_MAPPER = (rs, rowNum) -> new FeedbackResponse(
            rs.getLong("id"),
            rs.getLong("call_id"),
            rs.getString("call_subject"),
            rs.getLong("caller_id"),
            rs.getString("caller_name"),
            rs.getObject("agent_id", Long.class),
            rs.getString("agent_name"),
            rs.getInt("rating"),
            rs.getString("comments"),
            rs.getTimestamp("created_at").toInstant()
    );

    public FeedbackRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<FeedbackResponse> findAll(Integer rating, String search, int page, int size) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, rating, search);
        sql.append(" ORDER BY f.created_at DESC, f.id DESC LIMIT ? OFFSET ? ");
        params.add(size);
        params.add(page * size);
        return jdbcTemplate.query(sql.toString(), FEEDBACK_MAPPER, params.toArray());
    }

    public long countAll(Integer rating, String search) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*)
                FROM feedback f
                JOIN call_logs cl ON cl.id = f.call_id
                JOIN callers c ON c.id = cl.caller_id
                LEFT JOIN agents a ON a.id = cl.agent_id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        appendFilters(sql, params, rating, search);
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, params.toArray());
        return count != null ? count : 0L;
    }

    private void appendFilters(StringBuilder sql, List<Object> params, Integer rating, String search) {
        if (rating != null) {
            sql.append(" AND f.rating = ? ");
            params.add(rating);
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (c.full_name LIKE ? OR cl.subject LIKE ? OR f.comments LIKE ? OR a.full_name LIKE ?) ");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
    }

    public Optional<FeedbackResponse> findById(Long id) {
        var list = jdbcTemplate.query(BASE_SELECT + " WHERE f.id = ?", FEEDBACK_MAPPER, id);
        return list.stream().findFirst();
    }

    public boolean existsByCallId(Long callId) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM feedback WHERE call_id = ?", Integer.class, callId);
        return count != null && count > 0;
    }

    public Long create(Long callId, int rating, String comments) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO feedback (call_id, rating, comments) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, callId);
            ps.setInt(2, rating);
            ps.setString(3, comments);
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public long countTotal() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM feedback", Long.class);
        return count != null ? count : 0L;
    }

    public double getAverageRating() {
        Double avg = jdbcTemplate.queryForObject("SELECT COALESCE(AVG(rating), 0) FROM feedback", Double.class);
        return avg != null ? Math.round(avg * 100.0) / 100.0 : 0.0;
    }

    public Map<Integer, Long> getRatingDistribution() {
        Map<Integer, Long> dist = new LinkedHashMap<>();
        for (int r = 1; r <= 5; r++) {
            dist.put(r, 0L);
        }
        jdbcTemplate.query(
                "SELECT rating, COUNT(*) AS cnt FROM feedback GROUP BY rating",
                rs -> {
                    dist.put(rs.getInt("rating"), rs.getLong("cnt"));
                }
        );
        return dist;
    }
}
