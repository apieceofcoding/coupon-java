package com.apiece.coupon.application;

public class Admission {

    public static final Admission ADMITTED = new Admission(true, 0, 0);

    private final boolean admitted;
    private final long position;
    private final long estimatedWaitSeconds;

    public Admission(boolean admitted, long position, long estimatedWaitSeconds) {
        this.admitted = admitted;
        this.position = position;
        this.estimatedWaitSeconds = estimatedWaitSeconds;
    }

    public static Admission waiting(long position, int admitPerSecond) {
        return new Admission(false, position, (position + admitPerSecond - 1) / admitPerSecond);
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
