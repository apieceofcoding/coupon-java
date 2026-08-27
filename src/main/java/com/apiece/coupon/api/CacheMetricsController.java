package com.apiece.coupon.api;

import com.apiece.coupon.api.dto.CacheMetricsResponse;
import com.apiece.coupon.application.CacheMetrics;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/metrics/cache")
public class CacheMetricsController {

    private final CacheMetrics cacheMetrics;

    public CacheMetricsController(CacheMetrics cacheMetrics) {
        this.cacheMetrics = cacheMetrics;
    }

    @GetMapping
    public CacheMetricsResponse snapshot() {
        return CacheMetricsResponse.from(cacheMetrics.snapshot());
    }

    @PostMapping("/reset")
    public void reset() {
        cacheMetrics.reset();
    }
}
