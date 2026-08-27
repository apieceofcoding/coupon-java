package com.apiece.coupon.api.dto;

import com.apiece.coupon.application.Admission;

public class WaitingRoomResponse {

    private final boolean admitted;
    private final long position;
    private final long estimatedWaitSeconds;

    public WaitingRoomResponse(boolean admitted, long position, long estimatedWaitSeconds) {
        this.admitted = admitted;
        this.position = position;
        this.estimatedWaitSeconds = estimatedWaitSeconds;
    }

    public static WaitingRoomResponse from(Admission admission) {
        return new WaitingRoomResponse(
                admission.isAdmitted(),
                admission.getPosition(),
                admission.getEstimatedWaitSeconds()
        );
    }

    public boolean isAdmitted() {
        return admitted;
    }

    public long getPosition() {
        return position;
    }

    public long getEstimatedWaitSeconds() {
        return estimatedWaitSeconds;
    }
}
