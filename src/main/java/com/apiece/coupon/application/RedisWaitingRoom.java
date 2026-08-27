package com.apiece.coupon.application;

import com.apiece.coupon.infrastructure.cache.WaitingRoomEntry;
import com.apiece.coupon.infrastructure.cache.WaitingRoomProperties;
import com.apiece.coupon.infrastructure.cache.WaitingRoomRedisRepository;
import com.apiece.coupon.support.WaitingRoomNotEnteredException;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RedisWaitingRoom implements WaitingRoom {

    private final WaitingRoomRedisRepository waitingRoomRedisRepository;
    private final WaitingRoomProperties waitingRoomProperties;

    public RedisWaitingRoom(
            WaitingRoomRedisRepository waitingRoomRedisRepository,
            WaitingRoomProperties waitingRoomProperties
    ) {
        this.waitingRoomRedisRepository = waitingRoomRedisRepository;
        this.waitingRoomProperties = waitingRoomProperties;
    }

    @Override
    public Admission enter(long couponId, long userId) {
        WaitingRoomEntry entry = waitingRoomRedisRepository.enter(couponId, userId);
        return entry.admitted()
                ? Admission.ADMITTED
                : Admission.waiting(entry.position(), waitingRoomProperties.getAdmitPerSecond());
    }

    @Override
    public Admission status(long couponId, long userId) {
        Long position = waitingRoomRedisRepository.status(couponId, userId);
        if (position == null) {
            throw new WaitingRoomNotEnteredException();
        }
        if (position == 0L) {
            return Admission.ADMITTED;
        }
        return Admission.waiting(position, waitingRoomProperties.getAdmitPerSecond());
    }

    @Override
    public boolean isAdmitted(long couponId, long userId) {
        return waitingRoomRedisRepository.isAdmitted(couponId, userId);
    }

    // 배출 타이머. ShedLock 으로 매초 한 대만 돈다 (안 그러면 통과 속도가 서버 수만큼 곱해진다).
    @Scheduled(fixedRate = 1000)
    @SchedulerLock(name = "waiting-room-drain", lockAtLeastFor = "PT0.95S")
    public void drain() {
        for (Long couponId : waitingRoomRedisRepository.activeRooms()) {
            waitingRoomRedisRepository.drain(
                    couponId,
                    waitingRoomProperties.getAdmitPerSecond(),
                    waitingRoomProperties.getPassTtlMs()
            );
        }
    }
}
