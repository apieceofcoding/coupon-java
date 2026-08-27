package com.apiece.coupon.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.apiece.coupon.infrastructure.cache.WaitingRoomEntry;
import com.apiece.coupon.infrastructure.cache.WaitingRoomProperties;
import com.apiece.coupon.infrastructure.cache.WaitingRoomRedisRepository;
import com.apiece.coupon.support.WaitingRoomNotEnteredException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RedisWaitingRoomTest {

    private final WaitingRoomRedisRepository repository = mock(WaitingRoomRedisRepository.class);

    private RedisWaitingRoom room() {
        return new RedisWaitingRoom(repository, new WaitingRoomProperties(100, 30_000));
    }

    @Test
    @DisplayName("통과한 사용자는 ADMITTED")
    void admittedUserIsAdmitted() {
        when(repository.enter(1L, 7L)).thenReturn(new WaitingRoomEntry(true, 0L));
        assertTrue(room().enter(1L, 7L).isAdmitted());
    }

    @Test
    @DisplayName("대기 사용자는 순번과 예상 대기 시간을 받는다")
    void waitingUserGetsPositionAndEstimate() {
        when(repository.enter(1L, 7L)).thenReturn(new WaitingRoomEntry(false, 250L));
        Admission admission = room().enter(1L, 7L);
        assertFalse(admission.isAdmitted());
        assertEquals(250L, admission.getPosition());
        assertEquals(3L, admission.getEstimatedWaitSeconds()); // 250 / 100 올림
    }

    @Test
    @DisplayName("상태 조회는 대기열을 다시 등록하지 않고 기존 순번을 반환한다")
    void statusReturnsExistingPosition() {
        when(repository.status(1L, 7L)).thenReturn(250L);
        Admission admission = room().status(1L, 7L);
        assertFalse(admission.isAdmitted());
        assertEquals(250L, admission.getPosition());
        assertEquals(3L, admission.getEstimatedWaitSeconds());
    }

    @Test
    @DisplayName("상태 조회에서 아직 진입하지 않은 사용자는 실패한다")
    void statusFailsWhenNotEntered() {
        when(repository.status(1L, 7L)).thenReturn(null);
        assertThrows(WaitingRoomNotEnteredException.class, () -> room().status(1L, 7L));
    }

    @Test
    @DisplayName("드레인은 활성 대기실마다 통과시킨다")
    void drainAdmitsForEachActiveRoom() {
        when(repository.activeRooms()).thenReturn(List.of(1L, 2L));
        when(repository.drain(1L, 100, 30_000L)).thenReturn(100);
        when(repository.drain(2L, 100, 30_000L)).thenReturn(40);

        room().drain();

        verify(repository).drain(1L, 100, 30_000L);
        verify(repository).drain(2L, 100, 30_000L);
    }

    @Test
    @DisplayName("통과 속도와 입장권 TTL은 양수여야 한다")
    void admitRateAndPassTtlMustBePositive() {
        assertThrows(IllegalArgumentException.class,
                () -> new WaitingRoomProperties(0, 30_000));
        assertThrows(IllegalArgumentException.class,
                () -> new WaitingRoomProperties(100, 0));
    }
}
