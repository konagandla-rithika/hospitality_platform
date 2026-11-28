package com.hospitality.reservation.client;

import com.hospitality.reservation.dto.QuoteRequest;
import com.hospitality.reservation.dto.QuoteResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "pricing-service")
public interface PricingClient {

    @PostMapping("/api/pricing/quote")
    QuoteResponse quote(@RequestBody QuoteRequest request);
}
