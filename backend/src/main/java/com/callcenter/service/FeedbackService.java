package com.callcenter.service;

import com.callcenter.dto.FeedbackRequest;
import com.callcenter.dto.FeedbackResponse;
import com.callcenter.dto.FeedbackSummaryResponse;
import com.callcenter.dto.PageResponse;
import com.callcenter.exception.ConflictException;
import com.callcenter.exception.ResourceNotFoundException;
import com.callcenter.model.CallLog;
import com.callcenter.model.CallStatus;
import com.callcenter.repository.CallLogRepository;
import com.callcenter.repository.FeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final CallLogRepository callLogRepository;

    public FeedbackService(FeedbackRepository feedbackRepository, CallLogRepository callLogRepository) {
        this.feedbackRepository = feedbackRepository;
        this.callLogRepository = callLogRepository;
    }

    public PageResponse<FeedbackResponse> listFeedback(Integer rating, String search, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        List<FeedbackResponse> items = feedbackRepository.findAll(rating, search, safePage, safeSize);
        long total = feedbackRepository.countAll(rating, search);
        return PageResponse.of(items, safePage, safeSize, total);
    }

    public FeedbackResponse getFeedback(Long id) {
        return feedbackRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found with ID: " + id));
    }

    @Transactional
    public FeedbackResponse submitFeedback(FeedbackRequest request) {
        CallLog call = callLogRepository.findById(request.callId())
                .orElseThrow(() -> new ResourceNotFoundException("Call not found with ID: " + request.callId()));

        if (call.status() != CallStatus.COMPLETED) {
            throw new ConflictException("Feedback can only be submitted for COMPLETED calls. Current status: " + call.status());
        }

        if (feedbackRepository.existsByCallId(request.callId())) {
            throw new ConflictException("Feedback has already been submitted for call #" + request.callId() + ".");
        }

        String comments = (request.comments() == null || request.comments().isBlank()) ? null : request.comments().trim();
        Long id = feedbackRepository.create(request.callId(), request.rating(), comments);
        return getFeedback(id);
    }

    public FeedbackSummaryResponse getSummary() {
        return new FeedbackSummaryResponse(
                feedbackRepository.countTotal(),
                feedbackRepository.getAverageRating(),
                feedbackRepository.getRatingDistribution()
        );
    }
}
