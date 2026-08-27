package com.apiece.coupon.batch;

public class CouponReconcileOutcome {

    private final int autoFixed;
    private final long redisDbDrift;
    private final boolean driftAlert;

    public CouponReconcileOutcome(int autoFixed, long redisDbDrift, boolean driftAlert) {
        this.autoFixed = autoFixed;
        this.redisDbDrift = redisDbDrift;
        this.driftAlert = driftAlert;
    }

    public int getAutoFixed() {
        return autoFixed;
    }

    public long getRedisDbDrift() {
        return redisDbDrift;
    }

    public boolean isDriftAlert() {
        return driftAlert;
    }
}
