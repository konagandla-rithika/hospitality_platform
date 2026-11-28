package com.hospitality.pricing.controller;

import com.hospitality.pricing.dto.QuoteRequest;
import com.hospitality.pricing.dto.QuoteResponse;
import com.hospitality.pricing.service.PricingEngine;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pricing")
public class PricingController {

    private final PricingEngine engine;

    public PricingController(PricingEngine engine) {
        this.engine = engine;
    }

    @PostMapping("/quote")
    public QuoteResponse quote(@Valid @RequestBody QuoteRequest request) {
        return engine.quote(request);
    }
}
