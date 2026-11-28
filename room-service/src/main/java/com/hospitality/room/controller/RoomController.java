package com.hospitality.room.controller;

import com.hospitality.room.dto.RoomRequest;
import com.hospitality.room.dto.RoomResponse;
import com.hospitality.room.dto.RoomStatusRequest;
import com.hospitality.room.service.RoomService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public List<RoomResponse> list(@RequestParam(required = false) String type,
                                   @RequestParam(required = false) String status) {
        return roomService.findAll(type, status);
    }

    @GetMapping("/bookable")
    public List<RoomResponse> bookable(@RequestParam(required = false) String type) {
        return roomService.findBookable(type);
    }

    @GetMapping("/occupancy")
    public Map<String, Object> occupancy() {
        double rate = roomService.currentOccupancyRate();
        return Map.of("occupancyRate", Math.round(rate * 10000d) / 10000d);
    }

    @GetMapping("/{id}")
    public RoomResponse get(@PathVariable Long id) {
        return roomService.findById(id);
    }

    @PostMapping
    public ResponseEntity<RoomResponse> create(@Valid @RequestBody RoomRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(roomService.create(request));
    }

    @PutMapping("/{id}")
    public RoomResponse update(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return roomService.update(id, request);
    }

    /** Called by reservation-service on booking, check-in, check-out and cancellation. */
    @PutMapping("/{id}/status")
    public RoomResponse changeStatus(@PathVariable Long id, @Valid @RequestBody RoomStatusRequest body) {
        return roomService.changeStatus(id, body.getStatus());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        roomService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
