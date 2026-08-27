package com.apiece.coupon.infrastructure.messaging;

import com.apiece.coupon.domain.CouponRepository;
import com.apiece.coupon.domain.Issuance;
import com.apiece.coupon.domain.IssuanceRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class IssuanceTransactionalWriter {

    private final IssuanceRepository issuanceRepository;
    private final CouponRepository couponRepository;

    public IssuanceTransactionalWriter(
            IssuanceRepository issuanceRepository,
            CouponRepository couponRepository
    ) {
        this.issuanceRepository = issuanceRepository;
        this.couponRepository = couponRepository;
    }

    @Transactional
    public void insertAndIncrement(IssuanceRequested event) {
        if (issuanceRepository.existsByUserIdAndCouponId(event.getUserId(), event.getCouponId())) {
            return;
        }

        issuanceRepository.save(new Issuance(
                event.getUserId(),
                event.getCouponId(),
                event.getIssuedAt(),
                event.getExpiresAt()
        ));
        couponRepository.incrementIssuedQuantity(event.getCouponId());
    }

    @Transactional(readOnly = true)
    public boolean isAlreadyApplied(IssuanceRequested event) {
        return issuanceRepository.existsByUserIdAndCouponId(event.getUserId(), event.getCouponId());
    }
}
