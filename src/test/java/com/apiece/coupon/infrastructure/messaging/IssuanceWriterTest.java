package com.apiece.coupon.infrastructure.messaging;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class IssuanceWriterTest {

    private final IssuanceTransactionalWriter transactional = mock(IssuanceTransactionalWriter.class);
    private final IssuanceWriter writer = new IssuanceWriter(transactional);
    private final IssuanceRequested event = new IssuanceRequested(
            1L,
            42L,
            LocalDateTime.now(),
            LocalDateTime.now().plusDays(7)
    );

    @Test
    @DisplayName("같은 발급 시도가 이미 저장됐으면 멱등 처리")
    void treatsDuplicateAsIdempotent() {
        doThrow(new DataIntegrityViolationException("duplicate"))
                .when(transactional).insertAndIncrement(event);
        when(transactional.isAlreadyApplied(event)).thenReturn(true);

        writer.write(event);
    }

    @Test
    @DisplayName("다른 DB 제약 오류는 DLT로 가도록 다시 던짐")
    void rethrowsOtherConstraintViolations() {
        doThrow(new DataIntegrityViolationException("constraint"))
                .when(transactional).insertAndIncrement(event);
        when(transactional.isAlreadyApplied(event)).thenReturn(false);

        assertThrows(DataIntegrityViolationException.class, () -> writer.write(event));
    }
}
