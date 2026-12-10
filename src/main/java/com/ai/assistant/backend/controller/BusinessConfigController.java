package com.ai.assistant.backend.controller;

import com.ai.assistant.backend.response.BusinessConfigResponse;
import com.ai.assistant.backend.service.BusinessConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/config")
@Tag(name = "Business Config", description = "Business hours, policies, FAQs, and capacity configuration")
public class BusinessConfigController {

    private final BusinessConfigService businessConfigService;

    public BusinessConfigController(BusinessConfigService businessConfigService) {
        this.businessConfigService = businessConfigService;
    }

    @GetMapping
    @Operation(summary = "Get business configuration and policies")
    public ResponseEntity<BusinessConfigResponse> getConfig(@RequestParam(required = false) UUID tenantId) {
        return ResponseEntity.ok(businessConfigService.getConfig(tenantId));
    }
}
