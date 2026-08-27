package com.apiece.coupon.batch;

import com.apiece.coupon.domain.Coupon;
import com.apiece.coupon.domain.CouponRepository;
import com.apiece.coupon.domain.IssuanceRepository;
import com.apiece.coupon.infrastructure.cache.CouponReconcileRedisRepository;
import com.apiece.coupon.infrastructure.cache.SoldOutProperties;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class CouponReconciler {

    private static final Logger log = LoggerFactory.getLogger(CouponReconciler.class);

    private final CouponRepository couponRepository;
    private final IssuanceRepository issuanceRepository;
    private final CouponReconcileRedisRepository reconcileRedisRepository;
    private final SoldOutProperties soldOutProperties;

    public CouponReconciler(
            CouponRepository couponRepository,
            IssuanceRepository issuanceRepository,
            CouponReconcileRedisRepository reconcileRedisRepository,
            SoldOutProperties soldOutProperties
    ) {
        this.couponRepository = couponRepository;
        this.issuanceRepository = issuanceRepository;
        this.reconcileRedisRepository = reconcileRedisRepository;
        this.soldOutProperties = soldOutProperties;
    }

    public CouponReconcileOutcome reconcile(long couponId) {
        Coupon coupon = couponRepository.findById(couponId).orElse(null);
        if (coupon == null) {
            return alert(couponId, "쿠폰 없음");
        }
        Long stockOrNull = reconcileRedisRepository.stock(couponId);
        if (stockOrNull == null) {
            return alert(couponId, "Redis stock 없음");
        }
        long stock = stockOrNull;
        long dbDrift = coupon.getTotalQuantity() - (coupon.getIssuedQuantity() + stock);
        boolean stockNegative = stock < 0;
        if (stockNegative) {
            log.warn("재고 음수 감지 coupon={} stock={}", couponId, stock);
        }
        if (dbDrift != 0L) {
            log.warn("DB 측 불일치 감지 coupon={} residual={} (자동 보정 불가, 사람 확인)", couponId, dbDrift);
        }
        if (stockNegative || dbDrift != 0L) {
            return new CouponReconcileOutcome(0, Math.abs(dbDrift), true);
        }

        int autoFixed = reconcileSoldOut(couponId, stock);
        long userDrift = coupon.getTotalQuantity() - (reconcileRedisRepository.userCount(couponId) + stock);
        boolean driftAlert = false;
        if (userDrift > 0) {
            Set<Long> redisUserIds = reconcileRedisRepository.userIds(couponId).stream()
                    .map(CouponReconciler::toLongOrNull)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            List<Long> missingUserIds = issuanceRepository.findUserIdsByCouponId(couponId).stream()
                    .filter(userId -> !redisUserIds.contains(userId))
                    .toList();
            if (missingUserIds.size() == userDrift) {
                reconcileRedisRepository.addUsers(couponId, missingUserIds);
                autoFixed++;
                log.info("auto-fix: 사용자 목록 SADD {}건 coupon={}", missingUserIds.size(), couponId);
            } else {
                driftAlert = true;
                log.warn("Redis 사용자 목록을 안전하게 복구할 수 없음 coupon={}", couponId);
            }
        } else if (userDrift < 0) {
            driftAlert = true;
            log.warn("Redis 사용자 목록 초과 감지 coupon={} residual={}", couponId, userDrift);
        }

        return new CouponReconcileOutcome(autoFixed, 0L, driftAlert);
    }

    private int reconcileSoldOut(long couponId, long stock) {
        boolean soldOut = reconcileRedisRepository.soldOutExists(couponId);
        if (stock > 0 && soldOut) {
            reconcileRedisRepository.deleteSoldOut(couponId);
            log.info("auto-fix: 매진 플래그 해제 coupon={}", couponId);
            return 1;
        }
        if (stock == 0L && !soldOut) {
            reconcileRedisRepository.setSoldOut(couponId, soldOutProperties.getTtlSeconds());
            log.info("auto-fix: 매진 플래그 설정 coupon={}", couponId);
            return 1;
        }
        return 0;
    }

    private CouponReconcileOutcome alert(long couponId, String reason) {
        log.warn("대상 확인 불가 coupon={} reason={} (수동 확인 필요)", couponId, reason);
        return new CouponReconcileOutcome(0, 0L, true);
    }

    // 숫자가 아니면 null. 형식이 깨진 값을 걸러내는 용도.
    private static Long toLongOrNull(String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
