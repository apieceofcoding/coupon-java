package com.apiece.coupon.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IssuanceRepository extends JpaRepository<Issuance, Long> {

    boolean existsByUserIdAndCouponId(long userId, long couponId);

    List<Issuance> findByUserIdOrderByIssuedAtDesc(long userId);
}
