package com.apiece.gateway;

import java.util.List;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import reactor.core.publisher.Mono;

@SpringBootApplication
public class GatewayApplication {

    private static final String USER_ID_HEADER = "X-User-Id";

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

    @Bean
    public KeyResolver userIdKeyResolver() {
        return exchange -> {
            // 강의에서는 기존 API의 사용자 식별 헤더를 사용한다. 운영에서는 인증된 principal을 키로 삼는다.
            Long userId = singleUserId(exchange.getRequest().getHeaders().get(USER_ID_HEADER));
            return userId == null ? Mono.empty() : Mono.just("user:" + userId);
        };
    }

    private static Long singleUserId(List<String> headerValues) {
        if (headerValues == null || headerValues.size() != 1) {
            return null;
        }
        Long userId = toLongOrNull(headerValues.getFirst());
        return userId != null && userId > 0 ? userId : null;
    }

    // 숫자가 아니면 null. 형식이 깨진 값을 걸러내는 용도.
    private static Long toLongOrNull(String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
