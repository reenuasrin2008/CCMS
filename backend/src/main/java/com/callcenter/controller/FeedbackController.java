package com.callcenter.controller;

import com.callcenter.dto.FeedbackRequest;
import com.callcenter.dto.FeedbackResponse;
import com.callcenter.dto.FeedbackSummaryResponse;
import com.callcenter.dto.PageResponse;
import com.callcenter.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @GetMapping
    public PageResponse<FeedbackResponse> list(
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return feedbackService.listFeedback(rating, search, page, size);
    }

    @GetMapping("/{id}")
    public FeedbackResponse getById(@PathVariable Long id) {
        return feedbackService.getFeedback(id);
    }

    @GetMapping("/summary")
    public FeedbackSummaryResponse summary() {
        return feedbackService.getSummary();
    }

    @PostMapping
    public ResponseEntity<FeedbackResponse> create(@Valid @RequestBody FeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feedbackService.submitFeedback(request));
    }
}
