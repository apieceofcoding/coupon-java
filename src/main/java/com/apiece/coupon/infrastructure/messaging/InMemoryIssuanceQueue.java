package com.apiece.coupon.infrastructure.messaging;

import com.apiece.coupon.support.QueueFullException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

@Component
public class InMemoryIssuanceQueue {

    private static final int CAPACITY = 10_000;
    private static final long POLL_TIMEOUT_MS = 100L;

    private final LinkedBlockingQueue<IssuanceRequested> queue = new LinkedBlockingQueue<>(CAPACITY);

    public void enqueue(IssuanceRequested event) {
        if (!queue.offer(event)) {
            throw new QueueFullException();
        }
    }

    public IssuanceRequested poll() throws InterruptedException {
        return queue.poll(POLL_TIMEOUT_MS, TimeUnit.MILLISECONDS);
    }

    public int size() {
        return queue.size();
    }
}
