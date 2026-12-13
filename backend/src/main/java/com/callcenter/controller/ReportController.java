package com.callcenter.controller;

import com.callcenter.dto.CallVolumePointDto;
import com.callcenter.repository.AnalyticsRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final AnalyticsRepository analyticsRepository;

    public ReportController(AnalyticsRepository analyticsRepository) {
        this.analyticsRepository = analyticsRepository;
    }

    @GetMapping("/daily")
    public List<CallVolumePointDto> daily(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(13);
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }
        return analyticsRepository.getDailyCallVolume(start, end);
    }

    @GetMapping("/weekly")
    public List<CallVolumePointDto> weekly(@RequestParam(defaultValue = "8") int weeks) {
        return analyticsRepository.getWeeklyCallVolume(Math.min(Math.max(weeks, 1), 52));
    }

    @GetMapping("/monthly")
    public List<CallVolumePointDto> monthly(@RequestParam(defaultValue = "6") int months) {
        return analyticsRepository.getMonthlyCallVolume(Math.min(Math.max(months, 1), 24));
    }
}
