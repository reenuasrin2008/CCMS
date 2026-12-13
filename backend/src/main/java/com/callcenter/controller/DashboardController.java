package com.callcenter.controller;

import com.callcenter.dto.AgentPerformanceDto;
import com.callcenter.dto.CallVolumePointDto;
import com.callcenter.dto.DashboardSummaryDto;
import com.callcenter.dto.FeedbackSummaryResponse;
import com.callcenter.repository.AnalyticsRepository;
import com.callcenter.service.FeedbackService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final AnalyticsRepository analyticsRepository;
    private final FeedbackService feedbackService;

    public DashboardController(AnalyticsRepository analyticsRepository, FeedbackService feedbackService) {
        this.analyticsRepository = analyticsRepository;
        this.feedbackService = feedbackService;
    }

    @GetMapping("/summary")
    public DashboardSummaryDto summary() {
        return analyticsRepository.getDashboardSummary();
    }

    @GetMapping("/call-volume")
    public List<CallVolumePointDto> callVolume(@RequestParam(defaultValue = "7") int days) {
        int safeDays = Math.min(Math.max(days, 1), 90);
        LocalDate to = LocalDate.now();
        LocalDate from = to.minusDays(safeDays - 1L);
        return analyticsRepository.getDailyCallVolume(from, to);
    }

    @GetMapping("/agent-performance")
    public List<AgentPerformanceDto> agentPerformance() {
        return analyticsRepository.getAgentPerformance();
    }

    @GetMapping("/satisfaction")
    public FeedbackSummaryResponse satisfaction() {
        return feedbackService.getSummary();
    }
}
