package com.apiece.coupon.batch;

import com.apiece.coupon.domain.Coupon;
import com.apiece.coupon.domain.CouponRepository;
import com.apiece.coupon.infrastructure.cache.CouponReconcileRedisRepository;
import com.apiece.coupon.infrastructure.cache.ReconcileProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class Reconciler {

    private static final Logger log = LoggerFactory.getLogger(Reconciler.class);

    private final CouponRepository couponRepository;
    private final CouponReconcileRedisRepository reconcileRedisRepository;
    private final ReconcileProperties reconcileProperties;
    private final CouponReconciler couponReconciler;

    public Reconciler(
            CouponRepository couponRepository,
            CouponReconcileRedisRepository reconcileRedisRepository,
            ReconcileProperties reconcileProperties,
            CouponReconciler couponReconciler
    ) {
        this.couponRepository = couponRepository;
        this.reconcileRedisRepository = reconcileRedisRepository;
        this.reconcileProperties = reconcileProperties;
        this.couponReconciler = couponReconciler;
    }

    @Scheduled(fixedRateString = "${coupon.reconcile.interval-ms}")
    public void scheduledRecent() {
        long cutoffMs = System.currentTimeMillis() - reconcileProperties.getGracePeriodMs();
        long fromMs = cutoffMs - reconcileProperties.getIntervalMs() * 2;
        List<Long> couponIds = reconcileRedisRepository.couponIdsIssuedBetween(fromMs, cutoffMs);
        reconcileCoupons(couponIds);
    }

    public ReconcileReport auditAll() {
        return reconcileCoupons(
                couponRepository.findAll().stream()
                        .map(Coupon::getId)
                        .filter(Objects::nonNull)
                        .toList()
        );
    }

    private ReconcileReport reconcileCoupons(List<Long> couponIds) {
        List<CouponReconcileOutcome> outcomes = new ArrayList<>();
        for (Long couponId : couponIds) {
            try {
                outcomes.add(couponReconciler.reconcile(couponId));
            } catch (Exception e) {
                log.warn("reconcile 중 예외 coupon={}, 다음 회차에 재시도", couponId, e);
                outcomes.add(new CouponReconcileOutcome(0, 0L, true));
            }
        }
        return new ReconcileReport(
                outcomes.stream().mapToInt(CouponReconcileOutcome::getAutoFixed).sum(),
                (int) outcomes.stream().filter(CouponReconcileOutcome::isDriftAlert).count(),
                outcomes.stream().mapToLong(CouponReconcileOutcome::getRedisDbDrift).sum()
        );
    }
}
