package com.tamara.insurance.repository;

import com.tamara.insurance.model.InstallmentPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InstallmentPlanRepository extends JpaRepository<InstallmentPlan, Long> {

    Optional<InstallmentPlan> findByPolicyNumber(String policyNumber);

    List<InstallmentPlan> findByPolicyNumberAndStatus(String policyNumber, com.tamara.insurance.model.PlanStatus status);
}
