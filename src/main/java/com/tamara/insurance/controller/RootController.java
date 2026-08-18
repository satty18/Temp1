package com.tamara.insurance.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RootController {

    @GetMapping("/")
    public Map<String, Object> index() {
        return Map.of(
                "service", "insurance-installment-service",
                "status", "UP",
                "endpoints", new String[]{
                        "POST /api/v1/plans",
                        "GET  /api/v1/plans/{id}",
                        "GET  /api/v1/plans/{id}/schedule",
                        "GET  /api/v1/plans/{id}/summary"
                }
        );
    }
}
