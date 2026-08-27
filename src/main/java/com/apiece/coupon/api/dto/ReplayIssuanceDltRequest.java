package com.apiece.coupon.api.dto;

import java.util.List;

public class ReplayIssuanceDltRequest {

    private final List<Long> ids;

    public ReplayIssuanceDltRequest(List<Long> ids) {
        this.ids = ids;
    }

    public List<Long> getIds() {
        return ids;
    }
}
