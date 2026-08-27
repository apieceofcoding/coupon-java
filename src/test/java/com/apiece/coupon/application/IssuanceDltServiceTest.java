package com.apiece.coupon.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.apiece.coupon.domain.IssuanceDltLog;
import com.apiece.coupon.domain.IssuanceDltLogRepository;
import com.apiece.coupon.domain.IssuanceDltStatus;
import java.nio.charset.StandardCharsets;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.support.KafkaHeaders;

class IssuanceDltServiceTest {

    private static final String VALID_PAYLOAD =
            "{\"couponId\":1,\"userId\":42,\"issuedAt\":\"2026-07-15T00:00:00\","
                    + "\"expiresAt\":\"2026-07-22T00:00:00\"}";

    private final IssuanceDltLogRepository issuanceDltLogRepository =
            mock(IssuanceDltLogRepository.class);
    private final IssuanceDltService service = new IssuanceDltService(issuanceDltLogRepository);

    @BeforeEach
    void setUp() {
        when(issuanceDltLogRepository.existsByMessageKey(anyString())).thenReturn(false);
        when(issuanceDltLogRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    @DisplayName("DLT 메시지 원문과 오류 메시지를 판단 없이 기록")
    void recordsPayloadAndErrorMessage() {
        ConsumerRecord<String, byte[]> record = record(VALID_PAYLOAD);
        record.headers().add(new RecordHeader(
                KafkaHeaders.DLT_EXCEPTION_MESSAGE,
                "MySQL connection failed".getBytes(StandardCharsets.UTF_8)));
        ArgumentCaptor<IssuanceDltLog> saved = ArgumentCaptor.forClass(IssuanceDltLog.class);

        service.record(record);

        verify(issuanceDltLogRepository).save(saved.capture());
        assertEquals("issuance.requested.DLT:0:10", saved.getValue().getMessageKey());
        assertEquals(VALID_PAYLOAD, saved.getValue().getPayload());
        assertEquals("MySQL connection failed", saved.getValue().getErrorMessage());
        assertEquals(IssuanceDltStatus.PENDING, saved.getValue().getStatus());
    }

    @Test
    @DisplayName("본문을 읽을 수 없어도 원문 그대로 기록")
    void recordsUnparsablePayloadAsIs() {
        ArgumentCaptor<IssuanceDltLog> saved = ArgumentCaptor.forClass(IssuanceDltLog.class);

        service.record(record("{"));

        verify(issuanceDltLogRepository).save(saved.capture());
        assertEquals("{", saved.getValue().getPayload());
        assertEquals(IssuanceDltStatus.PENDING, saved.getValue().getStatus());
    }

    @Test
    @DisplayName("이미 기록한 Kafka 레코드는 다시 저장하지 않음")
    void skipsAlreadyRecordedKafkaRecord() {
        when(issuanceDltLogRepository.existsByMessageKey("issuance.requested.DLT:0:10"))
                .thenReturn(true);

        service.record(record(VALID_PAYLOAD));

        verify(issuanceDltLogRepository, never()).save(any());
    }

    private ConsumerRecord<String, byte[]> record(String payload) {
        return new ConsumerRecord<>(
                "issuance.requested.DLT",
                0,
                10L,
                "42",
                payload.getBytes(StandardCharsets.UTF_8)
        );
    }
}
