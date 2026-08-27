package com.apiece.coupon.infrastructure.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
public class IssuanceWriter {

    private static final Logger log = LoggerFactory.getLogger(IssuanceWriter.class);

    private final IssuanceTransactionalWriter issuanceTransactionalWriter;

    public IssuanceWriter(IssuanceTransactionalWriter issuanceTransactionalWriter) {
        this.issuanceTransactionalWriter = issuanceTransactionalWriter;
    }

    public void write(IssuanceRequested event) {
        try {
            issuanceTransactionalWriter.insertAndIncrement(event);
        } catch (DataIntegrityViolationException e) {
            if (!issuanceTransactionalWriter.isAlreadyApplied(event)) {
                throw e;
            }
            log.debug(
                    "이미 저장된 발급은 멱등 처리: couponId={}, userId={}",
                    event.getCouponId(),
                    event.getUserId()
            );
        }
    }
}
