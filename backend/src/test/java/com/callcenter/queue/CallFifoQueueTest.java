package com.callcenter.queue;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CallFifoQueueTest {

    @Test
    void enqueueAndDequeueFollowStrictFifoOrder() {
        CallFifoQueue queue = new CallFifoQueue();
        assertTrue(queue.isEmpty());
        assertEquals(0, queue.size());

        assertTrue(queue.enqueue(101L));
        assertTrue(queue.enqueue(102L));
        assertTrue(queue.enqueue(103L));

        assertFalse(queue.isEmpty());
        assertEquals(3, queue.size());
        assertEquals(101L, queue.peek().orElseThrow());

        assertEquals(101L, queue.dequeue().orElseThrow());
        assertEquals(102L, queue.dequeue().orElseThrow());
        assertEquals(103L, queue.dequeue().orElseThrow());
        assertTrue(queue.isEmpty());
        assertTrue(queue.dequeue().isEmpty());
        assertTrue(queue.peek().isEmpty());
    }

    @Test
    void preventsDuplicateEntriesAndNulls() {
        CallFifoQueue queue = new CallFifoQueue();
        assertFalse(queue.enqueue(null));
        assertTrue(queue.enqueue(10L));
        assertFalse(queue.enqueue(10L));
        assertEquals(1, queue.size());
    }

    @Test
    void removeUnlinksMiddleElementAndPreservesOrder() {
        CallFifoQueue queue = new CallFifoQueue();
        queue.enqueue(1L);
        queue.enqueue(2L);
        queue.enqueue(3L);

        assertTrue(queue.remove(2L));
        assertFalse(queue.remove(2L));
        assertEquals(List.of(1L, 3L), queue.snapshot());

        assertEquals(1L, queue.dequeue().orElseThrow());
        assertEquals(3L, queue.dequeue().orElseThrow());
        assertTrue(queue.isEmpty());
    }

    @Test
    void clearAndLoadRestoresOrderFromDbIds() {
        CallFifoQueue queue = new CallFifoQueue();
        queue.enqueue(99L);
        queue.clearAndLoad(List.of(5L, 6L, 7L));

        assertEquals(3, queue.size());
        assertFalse(queue.contains(99L));
        assertEquals(List.of(5L, 6L, 7L), queue.snapshot());
    }
}
