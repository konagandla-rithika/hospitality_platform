package com.hospitality.room;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Room catalogue + consumable inventory bounded context.
 * Owns: what rooms exist, their housekeeping state, and stock of amenities.
 * Does NOT own: who booked what (that is reservation-service).
 */
@SpringBootApplication
@EnableDiscoveryClient
public class RoomServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(RoomServiceApplication.class, args);
    }
}
