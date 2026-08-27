package com.apiece.coupon.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.apiece.coupon.api.dto.CreateCouponRequest;
import com.apiece.coupon.domain.Coupon;
import com.apiece.coupon.domain.CouponRepository;
import com.apiece.coupon.domain.Issuance;
import com.apiece.coupon.infrastructure.messaging.InMemoryIssuanceQueue;
import com.apiece.coupon.infrastructure.messaging.IssuanceRequested;
import com.apiece.coupon.support.AlreadyIssuedException;
import com.apiece.coupon.support.CouponNotFoundException;
import com.apiece.coupon.support.NotStartedException;
import com.apiece.coupon.support.QueueFullException;
import com.apiece.coupon.support.SoldOutException;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CouponServiceTest {

    private final CouponRepository couponRepository = mock(CouponRepository.class);
    private final CouponIssuer couponIssuer = mock(CouponIssuer.class);
    private final InMemoryIssuanceQueue issuanceQueue = mock(InMemoryIssuanceQueue.class);
    private final CouponService service =
            new CouponService(couponRepository, couponIssuer, issuanceQueue);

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
    @DisplayName("발급 성공시 큐에 IssuanceRequested 이벤트 enqueue + id 없는 Issuance 반환")
    void issue_enqueuesEventAndReturnsIssuanceWithoutId() {
        Coupon coupon = coupon(1L, 10, 0, null, 7);
        ArgumentCaptor<IssuanceRequested> captured = ArgumentCaptor.forClass(IssuanceRequested.class);
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));

        Issuance result = service.issue(1L, 42L);

        verify(couponIssuer).tryIssue(1L, 42L);
        verify(issuanceQueue).enqueue(captured.capture());
        assertEquals(42L, captured.getValue().getUserId());
        assertEquals(1L, captured.getValue().getCouponId());
        assertEquals(42L, result.getUserId());
        assertEquals(1L, result.getCouponId());
        assertNull(result.getId()); // 비동기 흐름이라 DB id 없음
    }

    @Test
    @DisplayName("행사 없으면 CouponNotFoundException")
    void issue_couponNotFound() {
        when(couponRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(CouponNotFoundException.class, () -> service.issue(99L, 42L));
    }

    @Test
    @DisplayName("시작 시각 전이면 NotStartedException")
    void issue_notStarted() {
        LocalDateTime future = LocalDateTime.now().plusDays(1);
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon(1L, 100, 0, future, 7)));
        assertThrows(NotStartedException.class, () -> service.issue(1L, 42L));
    }

    @Test
    @DisplayName("Issuer 가 SoldOutException 을 던지면 그대로 전파 (큐 enqueue 없음)")
    void issue_propagatesSoldOutWithoutEnqueue() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon(1L, 100, 0, null, 7)));
        doThrow(new SoldOutException()).when(couponIssuer).tryIssue(1L, 42L);

        assertThrows(SoldOutException.class, () -> service.issue(1L, 42L));
        verify(issuanceQueue, never()).enqueue(any());
    }

    @Test
    @DisplayName("Issuer 가 AlreadyIssuedException 을 던지면 그대로 전파")
    void issue_propagatesAlreadyIssuedFromIssuer() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon(1L, 100, 0, null, 7)));
        doThrow(new AlreadyIssuedException()).when(couponIssuer).tryIssue(1L, 42L);
        assertThrows(AlreadyIssuedException.class, () -> service.issue(1L, 42L));
    }

    @Test
    @DisplayName("큐가 가득 차면 QueueFullException 전파")
    void issue_propagatesQueueFull() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon(1L, 100, 0, null, 7)));
        doThrow(new QueueFullException()).when(issuanceQueue).enqueue(any());
        assertThrows(QueueFullException.class, () -> service.issue(1L, 42L));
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
