package com.callcenter.repository;

import com.callcenter.model.Role;
import com.callcenter.model.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Optional;

@Repository
public class UserRepository {

    private final JdbcTemplate jdbcTemplate;

    private static final RowMapper<User> USER_ROW_MAPPER = (rs, rowNum) -> new User(
            rs.getLong("id"),
            rs.getString("username"),
            rs.getString("email"),
            rs.getString("password_hash"),
            Role.valueOf(rs.getString("role")),
            rs.getString("full_name"),
            rs.getBoolean("enabled"),
            rs.getTimestamp("created_at").toInstant(),
            rs.getTimestamp("updated_at").toInstant()
    );

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<User> findByUsername(String username) {
        var list = jdbcTemplate.query(
                "SELECT id, username, email, password_hash, role, full_name, enabled, created_at, updated_at FROM users WHERE username = ?",
                USER_ROW_MAPPER,
                username
        );
        return list.stream().findFirst();
    }

    public Optional<User> findById(Long id) {
        var list = jdbcTemplate.query(
                "SELECT id, username, email, password_hash, role, full_name, enabled, created_at, updated_at FROM users WHERE id = ?",
                USER_ROW_MAPPER,
                id
        );
        return list.stream().findFirst();
    }

    public Optional<Long> findAgentIdByUserId(Long userId) {
        var list = jdbcTemplate.query(
                "SELECT id FROM agents WHERE user_id = ?",
                (rs, rowNum) -> rs.getLong("id"),
                userId
        );
        return list.stream().findFirst();
    }

    public boolean existsByUsername(String username) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE username = ?",
                Integer.class,
                username
        );
        return count != null && count > 0;
    }

    public boolean existsByEmail(String email) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email = ?",
                Integer.class,
                email
        );
        return count != null && count > 0;
    }

    public Long create(String username, String email, String passwordHash, Role role, String fullName) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO users (username, email, password_hash, role, full_name, enabled) VALUES (?, ?, ?, ?, ?, TRUE)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, username);
            ps.setString(2, email);
            ps.setString(3, passwordHash);
            ps.setString(4, role.name());
            ps.setString(5, fullName);
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public void updatePasswordHash(Long userId, String newPasswordHash) {
        jdbcTemplate.update(
                "UPDATE users SET password_hash = ? WHERE id = ?",
                newPasswordHash,
                userId
        );
    }
}
