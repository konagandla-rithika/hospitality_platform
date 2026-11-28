package com.hospitality.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Single entry point for every client. Responsibilities:
 *  - route by Eureka service name with client-side load balancing (lb://)
 *  - verify the JWT once, at the edge, so downstream services stay simple
 *  - enforce coarse role rules per route
 *  - apply CORS and per-client rate limiting policy in one place
 */
@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
