package com.apiece.coupon.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.apiece.coupon.domain.Issuance;
import com.apiece.coupon.domain.IssuanceRepository;
import com.apiece.coupon.domain.IssuanceStatus;
import com.apiece.coupon.support.AlreadyUsedException;
import com.apiece.coupon.support.ExpiredException;
import com.apiece.coupon.support.IssuanceNotFoundException;
import com.apiece.coupon.support.NotOwnerException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class IssuanceServiceTest {

    private final IssuanceRepository issuanceRepository = mock(IssuanceRepository.class);
    private final IssuanceService service = new IssuanceService(issuanceRepository);

    @Test
    @DisplayName("사용 성공시 status USED + usedAt 기록")
    void use_marksUsed() {
        Issuance issuance = issuance(1L, 42L, 1L, 1);
        when(issuanceRepository.findById(1L)).thenReturn(Optional.of(issuance));

        Issuance result = service.use(1L, 42L);

        assertEquals(IssuanceStatus.USED, result.getStatus());
        assertNotNull(result.getUsedAt());
    }

    @Test
    @DisplayName("발급내역 없으면 IssuanceNotFoundException")
    void use_issuanceNotFound() {
        when(issuanceRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IssuanceNotFoundException.class, () -> service.use(99L, 42L));
    }

    @Test
    @DisplayName("본인 아니면 NotOwnerException")
    void use_notOwner() {
        when(issuanceRepository.findById(1L)).thenReturn(Optional.of(issuance(1L, 42L, 1L, 1)));
        assertThrows(NotOwnerException.class, () -> service.use(1L, 999L));
    }

    @Test
    @DisplayName("이미 사용된 쿠폰이면 AlreadyUsedException")
    void use_alreadyUsed() {
        Issuance used = issuance(1L, 42L, 1L, 1);
        used.setStatus(IssuanceStatus.USED);
        when(issuanceRepository.findById(1L)).thenReturn(Optional.of(used));
        assertThrows(AlreadyUsedException.class, () -> service.use(1L, 42L));
    }

    @Test
    @DisplayName("만료된 쿠폰이면 ExpiredException (lazy 판단)")
    void use_expired() {
        Issuance expired = issuance(1L, 42L, 1L, -1); // 이미 만료
        when(issuanceRepository.findById(1L)).thenReturn(Optional.of(expired));
        assertThrows(ExpiredException.class, () -> service.use(1L, 42L));
    }

    @Test
    @DisplayName("findByUser는 발급 시각 역순 리스트 반환")
    void findByUser_returnsListOrderedByIssuedAtDesc() {
        List<Issuance> list = List.of(issuance(2L, 42L, 1L, 1), issuance(1L, 42L, 1L, 1));
        when(issuanceRepository.findByUserIdOrderByIssuedAtDesc(42L)).thenReturn(list);
        assertEquals(2, service.findByUser(42L).size());
    }

    private Issuance issuance(Long id, long userId, long couponId, long expiresIn) {
        LocalDateTime now = LocalDateTime.now();
        return new Issuance(
                userId,
                couponId,
                now,
                now.plusDays(expiresIn),
                IssuanceStatus.ISSUED,
                null,
                id
        );
    }
}
