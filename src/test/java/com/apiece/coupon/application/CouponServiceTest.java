package com.apiece.coupon.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.apiece.coupon.api.dto.CreateCouponRequest;
import com.apiece.coupon.domain.Coupon;
import com.apiece.coupon.domain.CouponRepository;
import com.apiece.coupon.domain.Issuance;
import com.apiece.coupon.infrastructure.messaging.IssuanceRequestProducer;
import com.apiece.coupon.infrastructure.messaging.IssuanceRequested;
import com.apiece.coupon.support.AlreadyIssuedException;
import com.apiece.coupon.support.CouponNotFoundException;
import com.apiece.coupon.support.NotStartedException;
import com.apiece.coupon.support.SoldOutException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CouponServiceTest {

    private final CouponRepository couponRepository = mock(CouponRepository.class);
    private final CouponIssuePolicyReader couponIssuePolicyReader = mock(CouponIssuePolicyReader.class);
    private final CouponIssuer couponIssuer = mock(CouponIssuer.class);
    private final IssuanceRequestProducer producer = mock(IssuanceRequestProducer.class);
    private final SoldOutState soldOutState = mock(SoldOutState.class);
    private final CouponService service = new CouponService(
            couponRepository, couponIssuePolicyReader, couponIssuer, producer, soldOutState);

    @Test
    @DisplayName("행사 생성하면 Redis 재고 키 초기화")
    void createCoupon_initsRedisStock() {
        Coupon saved = coupon(7L, 5000, 0, null, 7);
        when(couponRepository.save(any())).thenReturn(saved);

        Coupon result = service.createCoupon(new CreateCouponRequest("Flash Event", 5000, 7, null));

        assertEquals(7L, result.getId());
        verify(couponIssuer).initStock(7L, 5000);
    }

    @Test
    @DisplayName("발급 성공시 Kafka 로 IssuanceRequested publish + id 없는 Issuance 반환")
    void issue_publishesToKafkaAndReturnsIssuanceWithoutId() {
        ArgumentCaptor<IssuanceRequested> captured = ArgumentCaptor.forClass(IssuanceRequested.class);
        when(couponIssuePolicyReader.get(1L)).thenReturn(new CouponIssuePolicy(null, 7));

        Issuance result = service.issue(1L, 42L);

        verify(couponIssuer).tryIssue(1L, 42L);
        verify(producer).publish(captured.capture());
        assertEquals(42L, captured.getValue().getUserId());
        assertEquals(1L, captured.getValue().getCouponId());
        assertEquals(42L, result.getUserId());
        assertEquals(1L, result.getCouponId());
        assertNull(result.getId());
    }

    @Test
    @DisplayName("행사 없으면 CouponNotFoundException")
    void issue_couponNotFound() {
        when(couponIssuePolicyReader.get(99L)).thenThrow(new CouponNotFoundException());
        assertThrows(CouponNotFoundException.class, () -> service.issue(99L, 42L));
    }

    @Test
    @DisplayName("시작 시각 전이면 NotStartedException")
    void issue_notStarted() {
        LocalDateTime future = LocalDateTime.now().plusDays(1);
        when(couponIssuePolicyReader.get(1L)).thenReturn(new CouponIssuePolicy(future, 7));
        assertThrows(NotStartedException.class, () -> service.issue(1L, 42L));
    }

    @Test
    @DisplayName("Issuer 가 SoldOutException 을 던지면 그대로 전파 (publish 없음)")
    void issue_propagatesSoldOutWithoutPublish() {
        when(couponIssuePolicyReader.get(1L)).thenReturn(new CouponIssuePolicy(null, 7));
        doThrow(new SoldOutException()).when(couponIssuer).tryIssue(1L, 42L);

        assertThrows(SoldOutException.class, () -> service.issue(1L, 42L));
        verify(producer, never()).publish(any());
    }

    @Test
    @DisplayName("매진 fast-path 면 DB 조회 없이 SoldOutException")
    void issue_soldOutFastPath() {
        when(soldOutState.isSoldOut(1L)).thenReturn(true);

        assertThrows(SoldOutException.class, () -> service.issue(1L, 42L));
        verify(couponIssuePolicyReader, never()).get(anyLong());
        verify(couponRepository, never()).findById(anyLong());
        verify(producer, never()).publish(any());
    }

    @Test
    @DisplayName("Issuer 가 AlreadyIssuedException 을 던지면 그대로 전파")
    void issue_propagatesAlreadyIssuedFromIssuer() {
        when(couponIssuePolicyReader.get(1L)).thenReturn(new CouponIssuePolicy(null, 7));
        doThrow(new AlreadyIssuedException()).when(couponIssuer).tryIssue(1L, 42L);
        assertThrows(AlreadyIssuedException.class, () -> service.issue(1L, 42L));
    }

    private Coupon coupon(
            Long id,
            int totalQuantity,
            int issuedQuantity,
            LocalDateTime startsAt,
            int validityDays
    ) {
        return new Coupon(
                "테스트",
                totalQuantity,
                issuedQuantity,
                validityDays,
                startsAt,
                LocalDateTime.now(),
                id
        );
    }
}
