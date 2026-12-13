package com.callcenter.service;

import com.callcenter.dto.FeedbackRequest;
import com.callcenter.exception.ConflictException;
import com.callcenter.model.CallLog;
import com.callcenter.model.CallStatus;
import com.callcenter.repository.CallLogRepository;
import com.callcenter.repository.FeedbackRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    @Mock
    private FeedbackRepository feedbackRepository;
    @Mock
    private CallLogRepository callLogRepository;

    @InjectMocks
    private FeedbackService feedbackService;

    @Test
    void rejectsFeedbackForNonCompletedCall() {
        when(callLogRepository.findById(5L)).thenReturn(Optional.of(
                new CallLog(5L, 1L, 2L, "Ongoing", null, CallStatus.ONGOING, Instant.now(), Instant.now(), null, null, Instant.now(), Instant.now())
        ));

        assertThrows(ConflictException.class, () -> feedbackService.submitFeedback(new FeedbackRequest(5L, 5, "Great")));
    }

    @Test
    void rejectsDuplicateFeedbackForSameCall() {
        when(callLogRepository.findById(1L)).thenReturn(Optional.of(
                new CallLog(1L, 1L, 2L, "Done", null, CallStatus.COMPLETED, Instant.now(), Instant.now(), Instant.now(), 60, Instant.now(), Instant.now())
        ));
        when(feedbackRepository.existsByCallId(1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> feedbackService.submitFeedback(new FeedbackRequest(1L, 4, "Good")));
    }
}
