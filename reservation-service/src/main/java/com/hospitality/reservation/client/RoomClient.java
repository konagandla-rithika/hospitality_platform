package com.hospitality.reservation.client;

import com.hospitality.reservation.dto.RoomDto;
import java.util.List;
import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Declarative HTTP client. "room-service" is the Eureka registration name, not a
 * host: Spring Cloud LoadBalancer resolves it to a live instance at call time,
 * so instances can come and go without any configuration change here.
 */
@FeignClient(name = "room-service")
public interface RoomClient {

    @GetMapping("/api/rooms/{id}")
    RoomDto getRoom(@PathVariable("id") Long id);

    @GetMapping("/api/rooms/bookable")
    List<RoomDto> getBookableRooms(@RequestParam(name = "type", required = false) String type);

    @PutMapping("/api/rooms/{id}/status")
    RoomDto updateStatus(@PathVariable("id") Long id, @RequestBody Map<String, String> body);

    @GetMapping("/api/rooms/occupancy")
    Map<String, Object> getOccupancy();
}
