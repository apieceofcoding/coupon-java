package com.apiece.coupon.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.apiece.coupon.api.dto.CreateCouponRequest;
import com.apiece.coupon.domain.Coupon;
import com.apiece.coupon.domain.CouponRepository;
import com.apiece.coupon.domain.Issuance;
import com.apiece.coupon.domain.IssuanceRepository;
import com.apiece.coupon.support.AlreadyIssuedException;
import com.apiece.coupon.support.CouponNotFoundException;
import com.apiece.coupon.support.NotStartedException;
import com.apiece.coupon.support.SoldOutException;
import org.springframework.dao.DataIntegrityViolationException;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CouponServiceTest {

    private final CouponRepository couponRepository = mock(CouponRepository.class);
    private final IssuanceRepository issuanceRepository = mock(IssuanceRepository.class);
    private final CouponIssuer couponIssuer = mock(CouponIssuer.class);
    private final CouponService service =
            new CouponService(couponRepository, issuanceRepository, couponIssuer);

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
    @DisplayName("발급 성공시 issued_quantity 증가 + Issuance 저장")
    void issue_incrementsIssuedQuantityAndSavesIssuance() {
        Coupon coupon = coupon(1L, 10, 5, null, 7);
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));
        when(couponRepository.incrementIssuedQuantity(1L)).thenReturn(1);
        when(issuanceRepository.save(any(Issuance.class))).thenAnswer(invocation -> {
            Issuance captured = invocation.getArgument(0);
            captured.setId(99L);
            return captured;
        });

        Issuance result = service.issue(1L, 42L);

        verify(couponIssuer).tryIssue(1L, 42L);
        verify(couponRepository).incrementIssuedQuantity(1L);
        assertEquals(42L, result.getUserId());
        assertEquals(1L, result.getCouponId());
        assertNotNull(result.getExpiresAt());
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
    @DisplayName("Issuer 가 SoldOutException 을 던지면 그대로 전파")
    void issue_propagatesSoldOutFromIssuer() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon(1L, 100, 0, null, 7)));
        doThrow(new SoldOutException()).when(couponIssuer).tryIssue(1L, 42L);
        assertThrows(SoldOutException.class, () -> service.issue(1L, 42L));
    }

    @Test
    @DisplayName("Issuer 가 AlreadyIssuedException 을 던지면 그대로 전파")
    void issue_propagatesAlreadyIssuedFromIssuer() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon(1L, 100, 0, null, 7)));
        doThrow(new AlreadyIssuedException()).when(couponIssuer).tryIssue(1L, 42L);
        assertThrows(AlreadyIssuedException.class, () -> service.issue(1L, 42L));
    }

    @Test
    @DisplayName("Issuer 가 통과해도 DB UNIQUE 가 막으면 AlreadyIssuedException")
    void issue_alreadyIssuedByUniqueConstraint() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon(1L, 100, 0, null, 7)));
        when(couponRepository.incrementIssuedQuantity(1L)).thenReturn(1);
        when(issuanceRepository.save(any()))
                .thenThrow(new DataIntegrityViolationException("uk_issuance_user_coupon"));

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
                validityDays,
                startsAt,
                issuedQuantity,
                LocalDateTime.now(),
                id
        );
    }
}
