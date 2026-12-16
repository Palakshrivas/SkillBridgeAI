package com.skillbridge.controller;

import com.skillbridge.dto.PlatformDtos;
import com.skillbridge.service.impl.PlatformService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@Tag(name = "Platform", description = "Public health check and integration status (never exposes secrets)")
public class PlatformController {

    private final PlatformService platformService;

    public PlatformController(PlatformService platformService) {
        this.platformService = platformService;
    }

    @GetMapping("/api/health")
    @Operation(summary = "Liveness check")
    public Map<String, Object> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("service", "skillbridge-ai");
        body.put("version", "1.0.0");
        body.put("timestamp", Instant.now());
        return body;
    }

    @GetMapping("/api/platform/status")
    @Operation(summary = "Whether AI and Judge0 are live or running in clearly-labelled demo mode")
    public PlatformDtos.PlatformStatus status() {
        return platformService.status();
    }
}
