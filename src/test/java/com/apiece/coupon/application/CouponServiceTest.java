package com.apiece.coupon.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CouponServiceTest {

    private final CouponRepository couponRepository = mock(CouponRepository.class);
    private final IssuanceRepository issuanceRepository = mock(IssuanceRepository.class);
    private final CouponService service = new CouponService(couponRepository, issuanceRepository);

    @Test
    @DisplayName("행사 생성하면 저장된 Coupon 반환")
    void createCoupon_returnsSavedCoupon() {
        Coupon saved = coupon(1L, 100, 0, null, 7);
        when(couponRepository.save(any())).thenReturn(saved);

        Coupon result = service.createCoupon(new CreateCouponRequest("5월 행사", 100, 7, null));

        assertEquals(1L, result.getId());
        assertEquals(100, result.getTotalQuantity());
    }

    @Test
    @DisplayName("발급 성공시 issuedQuantity 증가 + Issuance 저장")
    void issue_increasesIssuedQuantityAndSavesIssuance() {
        Coupon coupon = coupon(1L, 10, 5, null, 7);
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon));
        when(issuanceRepository.existsByUserIdAndCouponId(42L, 1L)).thenReturn(false);
        when(issuanceRepository.save(any(Issuance.class))).thenAnswer(invocation -> {
            Issuance captured = invocation.getArgument(0);
            captured.setId(99L);
            return captured;
        });

        Issuance result = service.issue(1L, 42L);

        assertEquals(6, coupon.getIssuedQuantity());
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
    @DisplayName("매진이면 SoldOutException")
    void issue_soldOut() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon(1L, 5, 5, null, 7)));
        assertThrows(SoldOutException.class, () -> service.issue(1L, 42L));
    }

    @Test
    @DisplayName("이미 발급된 사용자면 AlreadyIssuedException")
    void issue_alreadyIssued() {
        when(couponRepository.findById(1L)).thenReturn(Optional.of(coupon(1L, 100, 0, null, 7)));
        when(issuanceRepository.existsByUserIdAndCouponId(42L, 1L)).thenReturn(true);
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
