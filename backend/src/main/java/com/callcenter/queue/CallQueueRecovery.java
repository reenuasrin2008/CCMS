package com.callcenter.queue;

import com.callcenter.repository.CallLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Restores the in-memory FIFO queue from MySQL on application startup
 * so waiting calls survive server restarts.
 */
@Component
public class CallQueueRecovery {

    private static final Logger log = LoggerFactory.getLogger(CallQueueRecovery.class);

    private final CallLogRepository callLogRepository;
    private final CallFifoQueue callFifoQueue;

    public CallQueueRecovery(CallLogRepository callLogRepository, CallFifoQueue callFifoQueue) {
        this.callLogRepository = callLogRepository;
        this.callFifoQueue = callFifoQueue;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void recoverWaitingCalls() {
        List<Long> waitingIds = callLogRepository.findWaitingCallIdsOrderedFifo();
        callFifoQueue.clearAndLoad(waitingIds);
        log.info("Recovered {} WAITING call(s) into CallFifoQueue from MySQL.", waitingIds.size());
    }
}
