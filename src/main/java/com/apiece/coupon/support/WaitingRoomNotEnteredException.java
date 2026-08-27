package com.apiece.coupon.support;

import org.springframework.http.HttpStatus;

public class WaitingRoomNotEnteredException extends DomainException {

    public WaitingRoomNotEnteredException() {
        this("대기실에 먼저 진입해야 합니다");
    }

    public WaitingRoomNotEnteredException(String message) {
        super("WAITING_ROOM_NOT_ENTERED", HttpStatus.NOT_FOUND, message);
    }
}
