package com.apiece.coupon.api;

import com.apiece.coupon.api.dto.IssuanceDltReplayResponse;
import com.apiece.coupon.api.dto.IssuanceDltResponse;
import com.apiece.coupon.api.dto.ReplayIssuanceDltRequest;
import com.apiece.coupon.application.IssuanceDltReplayService;
import com.apiece.coupon.application.IssuanceDltService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/issuance/dlt")
public class AdminIssuanceDltController {

    private final IssuanceDltService issuanceDltService;
    private final IssuanceDltReplayService issuanceDltReplayService;

    public AdminIssuanceDltController(
            IssuanceDltService issuanceDltService,
            IssuanceDltReplayService issuanceDltReplayService
    ) {
        this.issuanceDltService = issuanceDltService;
        this.issuanceDltReplayService = issuanceDltReplayService;
    }

    @GetMapping
    public List<IssuanceDltResponse> findRecent() {
        return issuanceDltService.findRecent().stream()
                .map(IssuanceDltResponse::from)
                .toList();
    }

    @PostMapping("/replay")
    public IssuanceDltReplayResponse replay(@RequestBody ReplayIssuanceDltRequest request) {
        return new IssuanceDltReplayResponse(issuanceDltReplayService.replay(request.getIds()));
    }
}
