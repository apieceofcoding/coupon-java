package com.apiece.coupon.api.dto;

public class IssuanceDltReplayResponse {

    private final int replayedCount;

    public IssuanceDltReplayResponse(int replayedCount) {
        this.replayedCount = replayedCount;
    }

    public int getReplayedCount() {
        return replayedCount;
    }
}
