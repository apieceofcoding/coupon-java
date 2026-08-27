package com.apiece.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

class GatewayApplicationTest {

    private final KeyResolver keyResolver = new GatewayApplication().userIdKeyResolver();

    @Test
    @DisplayName("양의 정수 사용자 ID를 Rate Limit 키로 사용한다")
    void usesPositiveUserIdAsRateLimitKey() {
        assertEquals("user:42", resolve("42"));
    }

    @Test
    @DisplayName("유효하지 않은 사용자 ID는 거부한다")
    void rejectsInvalidUserId() {
        assertNull(resolve());
        assertNull(resolve("0"));
        assertNull(resolve("not-a-number"));
        assertNull(resolve("1", "2"));
    }

    private String resolve(String... userIds) {
        MockServerHttpRequest.BaseBuilder<?> builder = MockServerHttpRequest.get("/");
        if (userIds.length > 0) {
            builder.header("X-User-Id", userIds);
        }
        return keyResolver.resolve(MockServerWebExchange.from(builder.build())).block();
    }
}
