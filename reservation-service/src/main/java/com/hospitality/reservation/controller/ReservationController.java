package com.hospitality.reservation.controller;

import com.hospitality.reservation.dto.ReservationRequest;
import com.hospitality.reservation.dto.ReservationResponse;
import com.hospitality.reservation.dto.RoomDto;
import com.hospitality.reservation.service.ReservationService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * X-User-Name and X-User-Role are injected by the API gateway after it verifies
 * the JWT. They are never read from a client-supplied header, because the gateway
 * strips any inbound copy before forwarding.
 */
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping("/availability")
    public List<RoomDto> availability(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(required = false) String type) {
        return reservationService.findAvailableRooms(checkIn, checkOut, type);
    }

    @PostMapping
    public ResponseEntity<ReservationResponse> book(
            @Valid @RequestBody ReservationRequest request,
            @RequestHeader("X-User-Name") String username) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reservationService.create(request, username));
    }

    @GetMapping
    public List<ReservationResponse> list(
            @RequestHeader("X-User-Name") String username,
            @RequestHeader(value = "X-User-Role", defaultValue = "GUEST") String role) {
        return reservationService.findForCaller(username, role);
    }

    @GetMapping("/{id}")
    public ReservationResponse get(
            @PathVariable Long id,
            @RequestHeader("X-User-Name") String username,
            @RequestHeader(value = "X-User-Role", defaultValue = "GUEST") String role) {
        return reservationService.findOne(id, username, role);
    }

    @PostMapping("/{id}/check-in")
    public ReservationResponse checkIn(@PathVariable Long id,
                                       @RequestHeader(value = "X-User-Role", defaultValue = "GUEST") String role) {
        requireStaff(role);
        return reservationService.checkIn(id);
    }

    @PostMapping("/{id}/check-out")
    public ReservationResponse checkOut(@PathVariable Long id,
                                        @RequestHeader(value = "X-User-Role", defaultValue = "GUEST") String role) {
        requireStaff(role);
        return reservationService.checkOut(id);
    }

    @PostMapping("/{id}/cancel")
    public ReservationResponse cancel(
            @PathVariable Long id,
            @RequestHeader("X-User-Name") String username,
            @RequestHeader(value = "X-User-Role", defaultValue = "GUEST") String role) {
        return reservationService.cancel(id, username, role);
    }

    /** Second line of defence behind the gateway's route rules. */
    private void requireStaff(String role) {
        if (!"ADMIN".equalsIgnoreCase(role) && !"STAFF".equalsIgnoreCase(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "STAFF or ADMIN role required");
        }
    }
}
