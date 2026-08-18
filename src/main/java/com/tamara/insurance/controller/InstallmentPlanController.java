package com.tamara.insurance.controller;

import com.tamara.insurance.dto.CreatePlanRequest;
import com.tamara.insurance.dto.PlanResponse;
import com.tamara.insurance.dto.SummaryResponse;
import com.tamara.insurance.service.InstallmentPlanService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/plans")
public class InstallmentPlanController {

    private final InstallmentPlanService planService;

    public InstallmentPlanController(InstallmentPlanService planService) {
        this.planService = planService;
    }

    @PostMapping
    public ResponseEntity<PlanResponse> createPlan(@Valid @RequestBody CreatePlanRequest request) {
        PlanResponse response = planService.createPlan(request);
        return ResponseEntity
                .created(URI.create("/api/v1/plans/" + response.id()))
                .body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PlanResponse> getPlan(@PathVariable Long id) {
        return ResponseEntity.ok(planService.getPlan(id));
    }

    @GetMapping("/{id}/schedule")
    public ResponseEntity<PlanResponse> getSchedule(@PathVariable Long id) {
        return ResponseEntity.ok(planService.getPlan(id));
    }

    @GetMapping("/{id}/summary")
    public ResponseEntity<SummaryResponse> getSummary(@PathVariable Long id) {
        return ResponseEntity.ok(planService.getContractSummary(id));
    }
}
