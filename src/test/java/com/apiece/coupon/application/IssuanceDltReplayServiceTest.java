package com.apiece.coupon.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.apiece.coupon.domain.IssuanceDltLog;
import com.apiece.coupon.domain.IssuanceDltLogRepository;
import com.apiece.coupon.domain.IssuanceDltStatus;
import com.apiece.coupon.infrastructure.messaging.IssuanceRequestProducer;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class IssuanceDltReplayServiceTest {

    private static final String VALID_PAYLOAD =
            "{\"couponId\":1,\"userId\":42,\"issuedAt\":\"2026-07-15T00:00:00\","
                    + "\"expiresAt\":\"2026-07-22T00:00:00\"}";

    private final IssuanceDltLogRepository issuanceDltLogRepository =
            mock(IssuanceDltLogRepository.class);
    private final IssuanceRequestProducer issuanceRequestProducer =
            mock(IssuanceRequestProducer.class);
    private final IssuanceDltReplayService service =
            new IssuanceDltReplayService(issuanceDltLogRepository, issuanceRequestProducer);

    @Test
    @DisplayName("선택한 대기 메시지를 원본 토픽에 재발행")
    void republishesSelectedPendingLogs() {
        IssuanceDltLog first = log(1L, IssuanceDltStatus.PENDING, VALID_PAYLOAD);
        IssuanceDltLog second = log(2L, IssuanceDltStatus.PENDING, VALID_PAYLOAD);
        when(issuanceDltLogRepository.findAllByIdForUpdate(List.of(1L, 2L)))
                .thenReturn(List.of(first, second));

        int replayedCount = service.replay(List.of(1L, 2L));

        assertEquals(2, replayedCount);
        assertEquals(IssuanceDltStatus.REPLAYED, first.getStatus());
        assertEquals(IssuanceDltStatus.REPLAYED, second.getStatus());
        verify(issuanceRequestProducer, times(2)).publishAndWait(any());
    }

    @Test
    @DisplayName("본문을 복원할 수 없으면 재발행하지 않음")
    void doesNotRepublishWhenPayloadIsBroken() {
        IssuanceDltLog invalid = log(1L, IssuanceDltStatus.PENDING, "{");
        when(issuanceDltLogRepository.findAllByIdForUpdate(List.of(1L)))
                .thenReturn(List.of(invalid));

        assertThrows(Exception.class, () -> service.replay(List.of(1L)));

        assertEquals(IssuanceDltStatus.PENDING, invalid.getStatus());
        verify(issuanceRequestProducer, never()).publishAndWait(any());
    }

    @Test
    @DisplayName("이미 재발행한 메시지는 다시 보내지 않음")
    void doesNotResendAlreadyReplayedLog() {
        IssuanceDltLog replayed = log(1L, IssuanceDltStatus.REPLAYED, VALID_PAYLOAD);
        when(issuanceDltLogRepository.findAllByIdForUpdate(List.of(1L)))
                .thenReturn(List.of(replayed));

        assertThrows(IllegalStateException.class, () -> service.replay(List.of(1L)));

        verify(issuanceRequestProducer, never()).publishAndWait(any());
    }

    @Test
    @DisplayName("원본 토픽 발행 실패 시 replay 완료로 바꾸지 않음")
    void keepsPendingWhenPublishFails() {
        IssuanceDltLog pending = log(1L, IssuanceDltStatus.PENDING, VALID_PAYLOAD);
        when(issuanceDltLogRepository.findAllByIdForUpdate(List.of(1L)))
                .thenReturn(List.of(pending));
        doThrow(new IllegalStateException("publish failed"))
                .when(issuanceRequestProducer).publishAndWait(any());

        assertThrows(IllegalStateException.class, () -> service.replay(List.of(1L)));

        assertEquals(IssuanceDltStatus.PENDING, pending.getStatus());
    }

    private IssuanceDltLog log(long id, IssuanceDltStatus status, String payload) {
        return new IssuanceDltLog(
                "issuance.requested.DLT:0:" + id,
                payload,
                null,
                status,
                LocalDateTime.now(),
                id
        );
    }
}
