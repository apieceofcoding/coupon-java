package com.apiece.coupon.application;

public interface WaitingRoom {

    Admission enter(long couponId, long userId);

    Admission status(long couponId, long userId);

    boolean isAdmitted(long couponId, long userId);
}
