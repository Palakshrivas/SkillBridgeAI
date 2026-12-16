package com.skillbridge.controller;

import com.skillbridge.dto.PortfolioDtos;
import com.skillbridge.service.impl.PortfolioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Student Portfolio", description = "Privacy-controlled portfolio with a public, shareable view")
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @GetMapping("/api/portfolio")
    @Operation(summary = "Get my portfolio (creates it on first access)")
    public PortfolioDtos.PortfolioResponse mine() {
        return portfolioService.getMine();
    }

    @PutMapping("/api/portfolio")
    @Operation(summary = "Update portfolio details and visibility settings")
    public PortfolioDtos.PortfolioResponse update(@Valid @RequestBody PortfolioDtos.PortfolioUpdateRequest request) {
        return portfolioService.update(request);
    }

    @GetMapping("/api/portfolio/public/{slug}")
    @Operation(summary = "Public portfolio view (only when the student enabled public visibility)")
    public PortfolioDtos.PortfolioResponse publicView(@PathVariable String slug) {
        return portfolioService.getPublic(slug);
    }
}
