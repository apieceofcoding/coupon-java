package com.apiece.coupon.infrastructure.messaging;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class IssuanceRequestProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public IssuanceRequestProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(IssuanceRequested event) {
        kafkaTemplate.send(IssuanceTopics.REQUESTED, String.valueOf(event.getUserId()), event);
    }

    public void publishAndWait(IssuanceRequested event) {
        try {
            kafkaTemplate.send(IssuanceTopics.REQUESTED, String.valueOf(event.getUserId()), event)
                    .get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException(e);
        }
    }
}
