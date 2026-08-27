package com.apiece.coupon.batch;

public class ReconcileReport {

    private final int autoFixed;
    private final int driftAlerts;
    private final long redisDbDrift;

    public ReconcileReport(int autoFixed, int driftAlerts, long redisDbDrift) {
        this.autoFixed = autoFixed;
        this.driftAlerts = driftAlerts;
        this.redisDbDrift = redisDbDrift;
    }

    public int getAutoFixed() {
        return autoFixed;
    }

    public int getDriftAlerts() {
        return driftAlerts;
    }

    public long getRedisDbDrift() {
        return redisDbDrift;
    }
}
