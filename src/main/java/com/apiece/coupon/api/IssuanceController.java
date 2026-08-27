package com.apiece.coupon.api;

import com.apiece.coupon.api.dto.IssuanceResponse;
import com.apiece.coupon.application.IssuanceService;
import com.apiece.coupon.domain.Issuance;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/issuances")
public class IssuanceController {

    private final IssuanceService issuanceService;

    public IssuanceController(IssuanceService issuanceService) {
        this.issuanceService = issuanceService;
    }

    @PostMapping("/{issuanceId}/use")
    public IssuanceResponse use(
            @PathVariable Long issuanceId,
            @RequestHeader("X-User-Id") Long userId
    ) {
        Issuance issuance = issuanceService.use(issuanceId, userId);
        return IssuanceResponse.from(issuance);
    }
}
