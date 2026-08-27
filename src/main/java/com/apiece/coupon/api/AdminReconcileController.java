package com.apiece.coupon.api;

import com.apiece.coupon.api.dto.ReconcileRunResponse;
import com.apiece.coupon.batch.Reconciler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/reconcile")
public class AdminReconcileController {

    private final Reconciler reconciler;

    public AdminReconcileController(Reconciler reconciler) {
        this.reconciler = reconciler;
    }

    @PostMapping("/run")
    public ReconcileRunResponse run() {
        return ReconcileRunResponse.from(reconciler.auditAll());
    }
}
