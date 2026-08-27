package com.apiece.coupon.infrastructure.cache;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "coupon.waiting-room")
public class WaitingRoomProperties {

    private final int admitPerSecond;
    private final long passTtlMs;

    public WaitingRoomProperties(int admitPerSecond, long passTtlMs) {
        if (admitPerSecond <= 0) {
            throw new IllegalArgumentException("admitPerSecond must be positive");
        }
        if (passTtlMs <= 0) {
            throw new IllegalArgumentException("passTtlMs must be positive");
        }
        this.admitPerSecond = admitPerSecond;
        this.passTtlMs = passTtlMs;
    }

    public int getAdmitPerSecond() {
        return admitPerSecond;
    }

    public long getPassTtlMs() {
        return passTtlMs;
    }
}
