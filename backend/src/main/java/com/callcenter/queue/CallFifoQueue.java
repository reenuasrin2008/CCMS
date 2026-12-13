package com.callcenter.queue;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Custom thread-safe FIFO (First-In, First-Out) Queue for Call Center waiting calls.
 *
 * <p>Implemented with a doubly-linked node chain (head = oldest, tail = newest)
 * paired with a HashMap index for O(1) duplicate prevention and O(1) cancellation removal.</p>
 */
@Component
public class CallFifoQueue {

    private static final class Node {
        final Long callId;
        Node prev;
        Node next;

        Node(Long callId) {
            this.callId = callId;
        }
    }

    private final ReentrantLock lock = new ReentrantLock();
    private final Map<Long, Node> nodeIndex = new HashMap<>();
    private Node head;
    private Node tail;
    private int size;

    /**
     * Adds a call ID to the tail of the FIFO queue.
     *
     * @param callId non-null call ID
     * @return true if enqueued, false if null or already present (duplicate prevented)
     */
    public boolean enqueue(Long callId) {
        if (callId == null) {
            return false;
        }
        lock.lock();
        try {
            if (nodeIndex.containsKey(callId)) {
                return false;
            }
            Node node = new Node(callId);
            if (tail == null) {
                head = node;
                tail = node;
            } else {
                tail.next = node;
                node.prev = tail;
                tail = node;
            }
            nodeIndex.put(callId, node);
            size++;
            return true;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Removes and returns the oldest call ID at the head of the queue.
     */
    public Optional<Long> dequeue() {
        lock.lock();
        try {
            if (head == null) {
                return Optional.empty();
            }
            Node removed = head;
            unlink(removed);
            return Optional.of(removed.callId);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns the oldest call ID without removing it from the queue.
     */
    public Optional<Long> peek() {
        lock.lock();
        try {
            return head == null ? Optional.empty() : Optional.of(head.callId);
        } finally {
            lock.unlock();
        }
    }

    public boolean isEmpty() {
        lock.lock();
        try {
            return size == 0;
        } finally {
            lock.unlock();
        }
    }

    public int size() {
        lock.lock();
        try {
            return size;
        } finally {
            lock.unlock();
        }
    }

    public boolean contains(Long callId) {
        if (callId == null) {
            return false;
        }
        lock.lock();
        try {
            return nodeIndex.containsKey(callId);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Removes a specific call ID (e.g., when a waiting call is cancelled) in O(1) time.
     */
    public boolean remove(Long callId) {
        if (callId == null) {
            return false;
        }
        lock.lock();
        try {
            Node node = nodeIndex.get(callId);
            if (node == null) {
                return false;
            }
            unlink(node);
            return true;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns an ordered snapshot of all queued call IDs from oldest to newest.
     */
    public List<Long> snapshot() {
        lock.lock();
        try {
            List<Long> ids = new ArrayList<>(size);
            Node curr = head;
            while (curr != null) {
                ids.add(curr.callId);
                curr = curr.next;
            }
            return ids;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Rebuilds the in-memory queue from durable MySQL WAITING records on startup.
     */
    public void clearAndLoad(List<Long> orderedCallIds) {
        lock.lock();
        try {
            head = null;
            tail = null;
            size = 0;
            nodeIndex.clear();
            if (orderedCallIds != null) {
                for (Long callId : orderedCallIds) {
                    enqueue(callId);
                }
            }
        } finally {
            lock.unlock();
        }
    }

    private void unlink(Node node) {
        Node prev = node.prev;
        Node next = node.next;

        if (prev == null) {
            head = next;
        } else {
            prev.next = next;
        }

        if (next == null) {
            tail = prev;
        } else {
            next.prev = prev;
        }

        node.prev = null;
        node.next = null;
        nodeIndex.remove(node.callId);
        size--;
    }
}
