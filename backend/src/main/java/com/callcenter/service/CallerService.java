package com.callcenter.service;

import com.callcenter.dto.CallerRequest;
import com.callcenter.dto.CallerResponse;
import com.callcenter.dto.PageResponse;
import com.callcenter.exception.ConflictException;
import com.callcenter.exception.ResourceNotFoundException;
import com.callcenter.model.Caller;
import com.callcenter.repository.CallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CallerService {

    private final CallerRepository callerRepository;

    public CallerService(CallerRepository callerRepository) {
        this.callerRepository = callerRepository;
    }

    public PageResponse<CallerResponse> listCallers(String search, int page, int size, String sortBy, String sortDir) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        List<CallerResponse> items = callerRepository.findAll(search, safePage, safeSize, sortBy, sortDir);
        long total = callerRepository.countAll(search);
        return PageResponse.of(items, safePage, safeSize, total);
    }

    public CallerResponse getCaller(Long id) {
        Caller caller = callerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Caller not found with ID: " + id));
        long totalCalls = callerRepository.countCallsByCallerId(id);
        return CallerResponse.from(caller, totalCalls);
    }

    @Transactional
    public CallerResponse createCaller(CallerRequest request) {
        String phone = request.phoneNumber().trim();
        if (callerRepository.existsByPhoneNumber(phone, null)) {
            throw new ConflictException("A caller with phone number '" + phone + "' already exists.");
        }
        Long id = callerRepository.create(
                request.fullName().trim(),
                phone,
                normalizeNullable(request.email()),
                normalizeNullable(request.notes())
        );
        return getCaller(id);
    }

    @Transactional
    public CallerResponse updateCaller(Long id, CallerRequest request) {
        callerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Caller not found with ID: " + id));

        String phone = request.phoneNumber().trim();
        if (callerRepository.existsByPhoneNumber(phone, id)) {
            throw new ConflictException("Another caller already uses phone number '" + phone + "'.");
        }

        callerRepository.update(
                id,
                request.fullName().trim(),
                phone,
                normalizeNullable(request.email()),
                normalizeNullable(request.notes())
        );
        return getCaller(id);
    }

    @Transactional
    public void deleteCaller(Long id) {
        callerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Caller not found with ID: " + id));
        if (callerRepository.countCallsByCallerId(id) > 0) {
            throw new ConflictException("Cannot delete caller because they have existing call history.");
        }
        callerRepository.delete(id);
    }

    private String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
