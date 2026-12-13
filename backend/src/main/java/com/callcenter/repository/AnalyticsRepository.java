package com.callcenter.repository;

import com.callcenter.dto.AgentPerformanceDto;
import com.callcenter.dto.CallVolumePointDto;
import com.callcenter.dto.DashboardSummaryDto;
import com.callcenter.model.Availability;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class AnalyticsRepository {

    private final JdbcTemplate jdbcTemplate;

    public AnalyticsRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public DashboardSummaryDto getDashboardSummary() {
        return jdbcTemplate.queryForObject("""
                SELECT
                    (SELECT COUNT(*) FROM callers) AS total_callers,
                    (SELECT COUNT(*) FROM agents) AS total_agents,
                    (SELECT COUNT(*) FROM agents WHERE availability = 'AVAILABLE') AS available_agents,
                    (SELECT COUNT(*) FROM agents WHERE availability = 'BUSY') AS busy_agents,
                    (SELECT COUNT(*) FROM agents WHERE availability = 'OFFLINE') AS offline_agents,
                    (SELECT COUNT(*) FROM call_logs WHERE status = 'ONGOING') AS active_calls,
                    (SELECT COUNT(*) FROM call_logs WHERE status = 'WAITING') AS waiting_calls,
                    (SELECT COUNT(*) FROM call_logs WHERE status = 'COMPLETED') AS completed_calls,
                    (SELECT COUNT(*) FROM call_logs WHERE status = 'CANCELLED') AS cancelled_calls,
                    (SELECT COALESCE(AVG(duration_seconds), 0) FROM call_logs WHERE status = 'COMPLETED') AS avg_duration,
                    (SELECT COALESCE(AVG(rating), 0) FROM feedback) AS avg_rating,
                    (SELECT COUNT(*) FROM feedback) AS total_feedback
                """, (rs, rowNum) -> new DashboardSummaryDto(
                rs.getLong("total_callers"),
                rs.getLong("total_agents"),
                rs.getLong("available_agents"),
                rs.getLong("busy_agents"),
                rs.getLong("offline_agents"),
                rs.getLong("active_calls"),
                rs.getLong("waiting_calls"),
                rs.getLong("completed_calls"),
                rs.getLong("cancelled_calls"),
                Math.round(rs.getDouble("avg_duration") * 10.0) / 10.0,
                Math.round(rs.getDouble("avg_rating") * 100.0) / 100.0,
                rs.getLong("total_feedback")
        ));
    }

    public List<CallVolumePointDto> getDailyCallVolume(LocalDate from, LocalDate to) {
        return jdbcTemplate.query("""
                SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS bucket,
                       COUNT(*) AS total_calls,
                       SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_calls,
                       SUM(CASE WHEN status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled_calls,
                       COALESCE(AVG(CASE WHEN status = 'COMPLETED' THEN duration_seconds END), 0) AS avg_duration
                FROM call_logs
                WHERE DATE(created_at) BETWEEN ? AND ?
                GROUP BY DATE_FORMAT(created_at, '%Y-%m-%d')
                ORDER BY bucket ASC
                """, (rs, rowNum) -> new CallVolumePointDto(
                rs.getString("bucket"),
                rs.getLong("total_calls"),
                rs.getLong("completed_calls"),
                rs.getLong("cancelled_calls"),
                Math.round(rs.getDouble("avg_duration") * 10.0) / 10.0
        ), from, to);
    }

    public List<CallVolumePointDto> getWeeklyCallVolume(int weeks) {
        return jdbcTemplate.query("""
                SELECT DATE_FORMAT(DATE_SUB(DATE(created_at), INTERVAL WEEKDAY(created_at) DAY), '%Y-%m-%d') AS bucket,
                       COUNT(*) AS total_calls,
                       SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_calls,
                       SUM(CASE WHEN status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled_calls,
                       COALESCE(AVG(CASE WHEN status = 'COMPLETED' THEN duration_seconds END), 0) AS avg_duration
                FROM call_logs
                WHERE created_at >= DATE_SUB(NOW(), INTERVAL ? WEEK)
                GROUP BY bucket
                ORDER BY bucket ASC
                """, (rs, rowNum) -> new CallVolumePointDto(
                rs.getString("bucket"),
                rs.getLong("total_calls"),
                rs.getLong("completed_calls"),
                rs.getLong("cancelled_calls"),
                Math.round(rs.getDouble("avg_duration") * 10.0) / 10.0
        ), weeks);
    }

    public List<CallVolumePointDto> getMonthlyCallVolume(int months) {
        return jdbcTemplate.query("""
                SELECT DATE_FORMAT(created_at, '%Y-%m') AS bucket,
                       COUNT(*) AS total_calls,
                       SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_calls,
                       SUM(CASE WHEN status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled_calls,
                       COALESCE(AVG(CASE WHEN status = 'COMPLETED' THEN duration_seconds END), 0) AS avg_duration
                FROM call_logs
                WHERE created_at >= DATE_SUB(NOW(), INTERVAL ? MONTH)
                GROUP BY bucket
                ORDER BY bucket ASC
                """, (rs, rowNum) -> new CallVolumePointDto(
                rs.getString("bucket"),
                rs.getLong("total_calls"),
                rs.getLong("completed_calls"),
                rs.getLong("cancelled_calls"),
                Math.round(rs.getDouble("avg_duration") * 10.0) / 10.0
        ), months);
    }

    public List<AgentPerformanceDto> getAgentPerformance() {
        return jdbcTemplate.query("""
                SELECT a.id, a.agent_code, a.full_name, a.availability,
                       COUNT(CASE WHEN cl.status = 'COMPLETED' THEN 1 END) AS completed_calls,
                       COALESCE(AVG(CASE WHEN cl.status = 'COMPLETED' THEN cl.duration_seconds END), 0) AS avg_duration,
                       COALESCE(AVG(f.rating), 0) AS avg_rating
                FROM agents a
                LEFT JOIN call_logs cl ON cl.agent_id = a.id
                LEFT JOIN feedback f ON f.call_id = cl.id
                GROUP BY a.id, a.agent_code, a.full_name, a.availability
                ORDER BY completed_calls DESC, a.full_name ASC
                """, (rs, rowNum) -> new AgentPerformanceDto(
                rs.getLong("id"),
                rs.getString("agent_code"),
                rs.getString("full_name"),
                Availability.valueOf(rs.getString("availability")),
                rs.getLong("completed_calls"),
                Math.round(rs.getDouble("avg_duration") * 10.0) / 10.0,
                Math.round(rs.getDouble("avg_rating") * 100.0) / 100.0
        ));
    }
}
