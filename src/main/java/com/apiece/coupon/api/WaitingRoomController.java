package com.apiece.coupon.api;

import com.apiece.coupon.api.dto.WaitingRoomResponse;
import com.apiece.coupon.application.WaitingRoom;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/waiting-room")
public class WaitingRoomController {

    private final WaitingRoom waitingRoom;

    public WaitingRoomController(WaitingRoom waitingRoom) {
        this.waitingRoom = waitingRoom;
    }

    @PostMapping("/{couponId}")
    public WaitingRoomResponse enter(
            @PathVariable Long couponId,
            @RequestHeader("X-User-Id") Long userId
    ) {
        return WaitingRoomResponse.from(waitingRoom.enter(couponId, userId));
    }

    @GetMapping("/{couponId}")
    public WaitingRoomResponse status(
            @PathVariable Long couponId,
            @RequestHeader("X-User-Id") Long userId
    ) {
        return WaitingRoomResponse.from(waitingRoom.status(couponId, userId));
    }
}
