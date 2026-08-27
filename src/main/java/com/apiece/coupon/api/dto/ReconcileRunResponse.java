package com.apiece.coupon.api.dto;

import com.apiece.coupon.batch.ReconcileReport;

public class ReconcileRunResponse {

    private final int autoFixed;
    private final int driftAlerts;
    private final long redisDbDrift;

    public ReconcileRunResponse(int autoFixed, int driftAlerts, long redisDbDrift) {
        this.autoFixed = autoFixed;
        this.driftAlerts = driftAlerts;
        this.redisDbDrift = redisDbDrift;
    }

    public static ReconcileRunResponse from(ReconcileReport report) {
        return new ReconcileRunResponse(
                report.getAutoFixed(),
                report.getDriftAlerts(),
                report.getRedisDbDrift()
        );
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
