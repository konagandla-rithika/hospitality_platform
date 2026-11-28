package com.hospitality.pricing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Dynamic pricing bounded context. Stateless and side-effect free: given a room,
 * a date range and a demand signal it returns a quote. It is a separate service
 * because pricing rules change far more often than the booking workflow, and
 * because it is CPU-bound and may need to scale independently.
 */
@SpringBootApplication
@EnableDiscoveryClient
@ConfigurationPropertiesScan
public class PricingServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(PricingServiceApplication.class, args);
    }
}
