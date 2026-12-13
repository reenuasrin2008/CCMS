package com.callcenter.service;

import com.callcenter.dto.CallerRequest;
import com.callcenter.dto.CallerResponse;
import com.callcenter.exception.ConflictException;
import com.callcenter.model.Caller;
import com.callcenter.repository.CallerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CallerServiceTest {

    @Mock
    private CallerRepository callerRepository;

    @InjectMocks
    private CallerService callerService;

    @Test
    void createCallerRejectsDuplicatePhoneNumber() {
        when(callerRepository.existsByPhoneNumber("+1-555-2001", null)).thenReturn(true);

        CallerRequest req = new CallerRequest("Elena Rostova", "+1-555-2001", "elena@example.com", null);
        assertThrows(ConflictException.class, () -> callerService.createCaller(req));
        verify(callerRepository, never()).create(any(), any(), any(), any());
    }

    @Test
    void createCallerSucceedsWhenPhoneIsUnique() {
        when(callerRepository.existsByPhoneNumber("+1-555-9999", null)).thenReturn(false);
        when(callerRepository.create("Alex Ray", "+1-555-9999", "alex@example.com", null)).thenReturn(42L);
        when(callerRepository.findById(42L)).thenReturn(Optional.of(
                new Caller(42L, "Alex Ray", "+1-555-9999", "alex@example.com", null, Instant.now(), Instant.now())
        ));
        when(callerRepository.countCallsByCallerId(42L)).thenReturn(0L);

        CallerResponse resp = callerService.createCaller(new CallerRequest("Alex Ray", "+1-555-9999", "alex@example.com", null));
        assertEquals(42L, resp.id());
        assertEquals("Alex Ray", resp.fullName());
    }

    @Test
    void deleteCallerBlockedWhenCallLogsExist() {
        when(callerRepository.findById(1L)).thenReturn(Optional.of(
                new Caller(1L, "Elena", "+1-555-2001", null, null, Instant.now(), Instant.now())
        ));
        when(callerRepository.countCallsByCallerId(1L)).thenReturn(2L);

        assertThrows(ConflictException.class, () -> callerService.deleteCaller(1L));
        verify(callerRepository, never()).delete(anyLong());
    }
}
