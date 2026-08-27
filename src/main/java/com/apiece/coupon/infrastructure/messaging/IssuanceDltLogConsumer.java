package com.apiece.coupon.infrastructure.messaging;

import com.apiece.coupon.application.IssuanceDltService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class IssuanceDltLogConsumer {

    private final IssuanceDltService issuanceDltService;

    public IssuanceDltLogConsumer(IssuanceDltService issuanceDltService) {
        this.issuanceDltService = issuanceDltService;
    }

    @KafkaListener(
            topics = IssuanceTopics.REQUESTED_DLT,
            groupId = "issuance-dlt-log",
            containerFactory = "dltKafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<String, byte[]> record) {
        issuanceDltService.record(record);
    }
}
