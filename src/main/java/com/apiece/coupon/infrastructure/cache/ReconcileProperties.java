package com.apiece.coupon.infrastructure.cache;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "coupon.reconcile")
public class ReconcileProperties {

    private final long intervalMs;
    private final long gracePeriodMs;

    public ReconcileProperties(long intervalMs, long gracePeriodMs) {
        this.intervalMs = intervalMs;
        this.gracePeriodMs = gracePeriodMs;
    }

    public long getIntervalMs() {
        return intervalMs;
    }

    public long getGracePeriodMs() {
        return gracePeriodMs;
    }
}
