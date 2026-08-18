package com.tamara.insurance.service;

import com.tamara.insurance.dto.CreatePlanRequest;
import com.tamara.insurance.dto.PlanResponse;
import com.tamara.insurance.dto.SummaryResponse;

public interface InstallmentPlanService {

    PlanResponse createPlan(CreatePlanRequest request);

    PlanResponse getPlan(Long id);

    SummaryResponse getContractSummary(Long id);
}
