package com.apiece.coupon.batch;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.apiece.coupon.domain.Coupon;
import com.apiece.coupon.domain.CouponRepository;
import com.apiece.coupon.domain.IssuanceRepository;
import com.apiece.coupon.infrastructure.cache.CouponReconcileRedisRepository;
import com.apiece.coupon.infrastructure.cache.ReconcileProperties;
import com.apiece.coupon.infrastructure.cache.SoldOutProperties;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ReconcilerTest {

    private final CouponRepository couponRepository = mock(CouponRepository.class);
    private final IssuanceRepository issuanceRepository = mock(IssuanceRepository.class);
    private final CouponReconcileRedisRepository redis = mock(CouponReconcileRedisRepository.class);
    private final long gracePeriodMs = 10000L;
    private final ReconcileProperties reconcileProperties = new ReconcileProperties(60000, gracePeriodMs);
    private final CouponReconciler couponReconciler = new CouponReconciler(
            couponRepository,
            issuanceRepository,
            redis,
            new SoldOutProperties(86400, 1000)
    );
    private final Reconciler reconciler = new Reconciler(
            couponRepository,
            redis,
            reconcileProperties,
            couponReconciler
    );

    private final long couponId = 1L;

    private void setup(int total, int issued, long stock, long users, boolean soldOut) {
        Coupon coupon = coupon(total, issued);
        when(couponRepository.findAll()).thenReturn(List.of(coupon));
        when(couponRepository.findById(couponId)).thenReturn(Optional.of(coupon));
        when(redis.stock(couponId)).thenReturn(stock);
        when(redis.userCount(couponId)).thenReturn(users);
        when(redis.soldOutExists(couponId)).thenReturn(soldOut);
    }

    private Coupon coupon(int total, int issued) {
        return new Coupon("t", total, issued, 7, null, LocalDateTime.now(), couponId);
    }

    private List<Long> longRange(long fromInclusive, long toInclusive) {
        return LongStream.rangeClosed(fromInclusive, toInclusive).boxed().toList();
    }

    @Test
    @DisplayName("정합이면 아무 보정도 알람도 없음")
    void noFixAndNoAlertWhenConsistent() {
        setup(5000, 0, 5000, 0, false);

        ReconcileReport report = reconciler.auditAll();

        verify(redis, never()).addUsers(anyLong(), any());
        verify(redis, never()).deleteSoldOut(anyLong());
        verify(redis, never()).setSoldOut(anyLong(), anyLong());
        assertTrue(report.getAutoFixed() == 0
                && report.getDriftAlerts() == 0
                && report.getRedisDbDrift() == 0L);
    }

    @Test
    @DisplayName("목록 측 휘발이면 DB 의 누락 user_id 를 SADD 자동 보정")
    void autoFixesMissingUserIds() {
        setup(5000, 10, 4990, 0, false);
        when(issuanceRepository.findUserIdsByCouponId(couponId)).thenReturn(longRange(1L, 10L));
        when(redis.userIds(couponId)).thenReturn(Set.of());

        ReconcileReport report = reconciler.auditAll();

        verify(redis).addUsers(eq(couponId), argThat(userIds -> userIds.size() == 10));
        assertTrue(report.getAutoFixed() == 1
                && report.getDriftAlerts() == 0
                && report.getRedisDbDrift() == 0L);
    }

    @Test
    @DisplayName("재고 양수인데 매진 플래그 살아있으면 DEL 자동 보정")
    void clearsSoldOutFlagWhenStockRemains() {
        setup(5000, 0, 5000, 0, true);

        ReconcileReport report = reconciler.auditAll();

        verify(redis, times(1)).deleteSoldOut(couponId);
        assertTrue(report.getAutoFixed() == 1);
    }

    @Test
    @DisplayName("재고 0인데 매진 플래그 없으면 SET 자동 보정")
    void setsSoldOutFlagWhenStockExhausted() {
        setup(5000, 5000, 0, 5000, false);

        ReconcileReport report = reconciler.auditAll();

        verify(redis, times(1)).setSoldOut(couponId, 86400);
        assertTrue(report.getAutoFixed() == 1);
    }

    @Test
    @DisplayName("DB 측 불일치는 알람만 내고 자동 보정하지 않음")
    void alertsOnlyOnDbDrift() {
        setup(5000, 0, 4990, 10, true);

        ReconcileReport report = reconciler.auditAll();

        verify(redis, never()).addUsers(anyLong(), any());
        verify(redis, never()).deleteSoldOut(anyLong());
        verify(redis, never()).setSoldOut(anyLong(), anyLong());
        assertTrue(report.getDriftAlerts() == 1 && report.getRedisDbDrift() == 10L);
    }

    @Test
    @DisplayName("DB 측 불일치면 재고가 0이어도 매진 플래그를 설정하지 않음")
    void skipsSoldOutFlagOnDbDrift() {
        setup(5000, 4990, 0, 5000, false);

        ReconcileReport report = reconciler.auditAll();

        verify(redis, never()).setSoldOut(anyLong(), anyLong());
        assertTrue(report.getAutoFixed() == 0
                && report.getDriftAlerts() == 1
                && report.getRedisDbDrift() == 10L);
    }

    @Test
    @DisplayName("재고가 음수면 DB 측 잔차가 0이어도 자동 보정하지 않음")
    void skipsAutoFixOnNegativeStock() {
        setup(10, 11, -1, 0, false);
        when(issuanceRepository.findUserIdsByCouponId(couponId)).thenReturn(longRange(1L, 11L));

        ReconcileReport report = reconciler.auditAll();

        verify(redis, never()).addUsers(anyLong(), any());
        assertTrue(report.getAutoFixed() == 0
                && report.getDriftAlerts() == 1
                && report.getRedisDbDrift() == 0L);
    }

    @Test
    @DisplayName("Redis 사용자 목록이 DB보다 많으면 삭제하지 않고 알람")
    void alertsWhenRedisHasMoreUsersThanDb() {
        setup(5000, 10, 4990, 11, false);

        ReconcileReport report = reconciler.auditAll();

        verify(redis, never()).addUsers(anyLong(), any());
        assertTrue(report.getAutoFixed() == 0 && report.getDriftAlerts() == 1);
    }

    @Test
    @DisplayName("누락 수와 DB 사용자가 맞지 않으면 자동 보정하지 않고 알람")
    void alertsWhenMissingCountDoesNotMatch() {
        setup(5000, 10, 4990, 9, false);
        when(issuanceRepository.findUserIdsByCouponId(couponId)).thenReturn(longRange(1L, 10L));
        when(redis.userIds(couponId)).thenReturn(
                longRange(1L, 8L).stream().map(String::valueOf).collect(Collectors.toSet()));

        ReconcileReport report = reconciler.auditAll();

        verify(redis, never()).addUsers(anyLong(), any());
        assertTrue(report.getAutoFixed() == 0 && report.getDriftAlerts() == 1);
    }

    @Test
    @DisplayName("발급 window 밖 쿠폰은 검사하지 않음")
    void skipsCouponsOutsideIssueWindow() {
        when(redis.couponIdsIssuedBetween(anyLong(), anyLong())).thenReturn(List.of());

        reconciler.scheduledRecent();

        verify(couponRepository, never()).findById(anyLong());
    }

    @Test
    @DisplayName("최근 대사는 유예 시간을 두고 최근 두 구간을 겹쳐 검사")
    void recentReconcileOverlapsTwoWindows() {
        ArgumentCaptor<Long> fromSlot = ArgumentCaptor.forClass(Long.class);
        ArgumentCaptor<Long> toSlot = ArgumentCaptor.forClass(Long.class);
        when(redis.couponIdsIssuedBetween(anyLong(), anyLong())).thenReturn(List.of());

        long before = System.currentTimeMillis();
        reconciler.scheduledRecent();
        long after = System.currentTimeMillis();

        verify(redis).couponIdsIssuedBetween(fromSlot.capture(), toSlot.capture());
        assertTrue(toSlot.getValue() >= before - gracePeriodMs
                && toSlot.getValue() <= after - gracePeriodMs);
        assertTrue(toSlot.getValue() - fromSlot.getValue() == reconcileProperties.getIntervalMs() * 2);
    }

    @Test
    @DisplayName("수동 전체 대사는 Redis 최근 발급 기록 대신 DB 의 모든 쿠폰을 검사")
    void auditAllScansAllCouponsFromDb() {
        Coupon coupon = coupon(10, 0);
        when(couponRepository.findAll()).thenReturn(List.of(coupon));
        when(couponRepository.findById(couponId)).thenReturn(Optional.of(coupon));
        when(redis.stock(couponId)).thenReturn(10L);
        when(redis.userCount(couponId)).thenReturn(0L);
        when(redis.soldOutExists(couponId)).thenReturn(false);

        reconciler.auditAll();

        verify(couponRepository).findAll();
    }
}
