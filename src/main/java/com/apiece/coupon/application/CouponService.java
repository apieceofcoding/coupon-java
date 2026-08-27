package com.apiece.coupon.application;

import com.apiece.coupon.api.dto.CreateCouponRequest;
import com.apiece.coupon.domain.Coupon;
import com.apiece.coupon.domain.CouponRepository;
import com.apiece.coupon.domain.Issuance;
import com.apiece.coupon.domain.IssuanceRepository;
import com.apiece.coupon.support.AlreadyIssuedException;
import com.apiece.coupon.support.CouponNotFoundException;
import com.apiece.coupon.support.NotStartedException;
import org.springframework.dao.DataIntegrityViolationException;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CouponService {

    private final CouponRepository couponRepository;
    private final IssuanceRepository issuanceRepository;
    private final CouponIssuer couponIssuer;

    public CouponService(
            CouponRepository couponRepository,
            IssuanceRepository issuanceRepository,
            CouponIssuer couponIssuer
    ) {
        this.couponRepository = couponRepository;
        this.issuanceRepository = issuanceRepository;
        this.couponIssuer = couponIssuer;
    }

    @Transactional
    public Coupon createCoupon(CreateCouponRequest request) {
        Coupon coupon = couponRepository.save(
                new Coupon(
                        request.getName(),
                        request.getTotalQuantity(),
                        request.getValidityDays(),
                        request.getStartsAt()
                )
        );
        couponIssuer.initStock(Objects.requireNonNull(coupon.getId()), coupon.getTotalQuantity());
        return coupon;
    }

    @Transactional
    public Issuance issue(long couponId, long userId) {
        Coupon coupon = couponRepository.findById(couponId)
                .orElseThrow(CouponNotFoundException::new);

        LocalDateTime now = LocalDateTime.now();
        if (!coupon.isBookingOpen(now)) {
            throw new NotStartedException();
        }

        couponIssuer.tryIssue(couponId, userId);
        couponRepository.incrementIssuedQuantity(couponId);

        try {
            return issuanceRepository.save(
                    new Issuance(
                            userId,
                            couponId,
                            now,
                            now.plusDays(coupon.getValidityDays())
                    )
            );
        } catch (DataIntegrityViolationException e) {
            throw new AlreadyIssuedException();
        }
    }
}
