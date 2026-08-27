package com.apiece.coupon.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IssuanceRepository extends JpaRepository<Issuance, Long> {

    List<Issuance> findByUserIdOrderByIssuedAtDesc(long userId);

    boolean existsByUserIdAndCouponId(long userId, long couponId);

    @Query("SELECT i.userId FROM Issuance i WHERE i.couponId = :couponId")
    List<Long> findUserIdsByCouponId(@Param("couponId") Long couponId);
}
