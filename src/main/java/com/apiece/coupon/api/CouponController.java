package com.apiece.coupon.api;

import com.apiece.coupon.api.dto.CouponResponse;
import com.apiece.coupon.api.dto.CreateCouponRequest;
import com.apiece.coupon.api.dto.IssuanceResponse;
import com.apiece.coupon.application.CouponService;
import com.apiece.coupon.application.WaitingRoom;
import com.apiece.coupon.support.NoWaitingRoomPassException;
import com.apiece.coupon.domain.Coupon;
import com.apiece.coupon.domain.Issuance;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/coupons")
public class CouponController {

    private final CouponService couponService;
    private final WaitingRoom waitingRoom;

    public CouponController(CouponService couponService, WaitingRoom waitingRoom) {
        this.couponService = couponService;
        this.waitingRoom = waitingRoom;
    }

    @PostMapping
    public ResponseEntity<CouponResponse> create(@RequestBody CreateCouponRequest request) {
        Coupon coupon = couponService.createCoupon(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(CouponResponse.from(coupon));
    }

    @PostMapping("/{couponId}/issue")
    public IssuanceResponse issue(
            @PathVariable Long couponId,
            @RequestHeader("X-User-Id") Long userId
    ) {
        if (!waitingRoom.isAdmitted(couponId, userId)) {
            throw new NoWaitingRoomPassException();
        }
        Issuance issuance = couponService.issue(couponId, userId);
        return IssuanceResponse.from(issuance);
    }
}
