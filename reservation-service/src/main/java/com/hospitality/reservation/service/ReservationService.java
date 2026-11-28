package com.hospitality.reservation.service;

import com.hospitality.reservation.client.PricingClient;
import com.hospitality.reservation.client.RoomClient;
import com.hospitality.reservation.dto.QuoteRequest;
import com.hospitality.reservation.dto.QuoteResponse;
import com.hospitality.reservation.dto.ReservationRequest;
import com.hospitality.reservation.dto.ReservationResponse;
import com.hospitality.reservation.dto.RoomDto;
import com.hospitality.reservation.entity.Reservation;
import com.hospitality.reservation.entity.ReservationStatus;
import com.hospitality.reservation.repository.ReservationRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);
    private static final List<ReservationStatus> ACTIVE =
            List.of(ReservationStatus.CONFIRMED, ReservationStatus.CHECKED_IN);
    private static final int MAX_NIGHTS = 30;

    private final ReservationRepository repository;
    private final RoomClient roomClient;
    private final PricingClient pricingClient;
    private final RoomLockService roomLockService;

    public ReservationService(ReservationRepository repository,
                              RoomClient roomClient,
                              PricingClient pricingClient,
                              RoomLockService roomLockService) {
        this.repository = repository;
        this.roomClient = roomClient;
        this.pricingClient = pricingClient;
        this.roomLockService = roomLockService;
    }

    /** Rooms that are physically sellable AND free for the whole requested range. */
    public List<RoomDto> findAvailableRooms(LocalDate checkIn, LocalDate checkOut, String type) {
        validateRange(checkIn, checkOut);
        List<RoomDto> candidates = roomClient.getBookableRooms(type);
        Set<Long> booked = Set.copyOf(repository.findBookedRoomIds(checkIn, checkOut, ACTIVE));
        return candidates.stream()
                .filter(room -> !booked.contains(room.getId()))
                .collect(Collectors.toList());
    }

    @Transactional
    public ReservationResponse create(ReservationRequest request, String guestUsername) {
        validateRange(request.getCheckIn(), request.getCheckOut());

        RoomDto room = fetchRoom(request.getRoomId());
        if ("MAINTENANCE".equals(room.getStatus()) || "OUT_OF_SERVICE".equals(room.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Room " + room.getRoomNumber() + " is not sellable (" + room.getStatus() + ")");
        }
        if (request.getGuests() > room.getCapacity()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Room " + room.getRoomNumber() + " holds at most " + room.getCapacity() + " guests");
        }

        // Double-booking guard: serialise concurrent bookings of the same room with a
        // pessimistic lock on its lock row, then run the overlap check. The second
        // request blocks here until the first commits, and then sees its reservation.
        roomLockService.lock(request.getRoomId());
        List<Reservation> clashes = repository.findOverlapping(
                request.getRoomId(), request.getCheckIn(), request.getCheckOut(), ACTIVE);
        if (!clashes.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Room is already booked for part of " + request.getCheckIn() + " to " + request.getCheckOut());
        }

        BigDecimal total = quoteTotal(room, request.getCheckIn(), request.getCheckOut());

        Reservation reservation = new Reservation();
        reservation.setReservationCode(generateCode());
        reservation.setGuestUsername(guestUsername);
        reservation.setRoomId(room.getId());
        reservation.setRoomNumber(room.getRoomNumber());
        reservation.setRoomType(room.getType());
        reservation.setCheckIn(request.getCheckIn());
        reservation.setCheckOut(request.getCheckOut());
        reservation.setGuests(request.getGuests());
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setTotalAmount(total);
        reservation.setUpdatedAt(Instant.now());

        return ReservationResponse.from(repository.save(reservation));
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> findForCaller(String username, String role) {
        List<Reservation> found = isStaff(role)
                ? repository.findAll()
                : repository.findByGuestUsernameOrderByCheckInDesc(username);
        return found.stream().map(ReservationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ReservationResponse findOne(Long id, String username, String role) {
        Reservation reservation = getOrThrow(id);
        assertOwnership(reservation, username, role);
        return ReservationResponse.from(reservation);
    }

    @Transactional
    public ReservationResponse checkIn(Long id) {
        Reservation reservation = getOrThrow(id);
        if (reservation.getStatus() != ReservationStatus.CONFIRMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only a CONFIRMED reservation can be checked in (current: " + reservation.getStatus() + ")");
        }
        if (LocalDate.now().isBefore(reservation.getCheckIn())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Check-in is not allowed before " + reservation.getCheckIn());
        }
        reservation.setStatus(ReservationStatus.CHECKED_IN);
        reservation.setUpdatedAt(Instant.now());
        Reservation saved = repository.save(reservation);
        setRoomStatus(saved.getRoomId(), "OCCUPIED");
        return ReservationResponse.from(saved);
    }

    @Transactional
    public ReservationResponse checkOut(Long id) {
        Reservation reservation = getOrThrow(id);
        if (reservation.getStatus() != ReservationStatus.CHECKED_IN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only a CHECKED_IN reservation can be checked out (current: " + reservation.getStatus() + ")");
        }
        reservation.setStatus(ReservationStatus.CHECKED_OUT);
        reservation.setUpdatedAt(Instant.now());
        Reservation saved = repository.save(reservation);
        // Housekeeping first, not straight back to AVAILABLE.
        setRoomStatus(saved.getRoomId(), "CLEANING");
        return ReservationResponse.from(saved);
    }

    @Transactional
    public ReservationResponse cancel(Long id, String username, String role) {
        Reservation reservation = getOrThrow(id);
        assertOwnership(reservation, username, role);
        if (reservation.getStatus() == ReservationStatus.CHECKED_OUT
                || reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Reservation is already " + reservation.getStatus());
        }
        boolean wasCheckedIn = reservation.getStatus() == ReservationStatus.CHECKED_IN;
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservation.setUpdatedAt(Instant.now());
        Reservation saved = repository.save(reservation);
        if (wasCheckedIn) {
            setRoomStatus(saved.getRoomId(), "CLEANING");
        }
        return ReservationResponse.from(saved);
    }

    private BigDecimal quoteTotal(RoomDto room, LocalDate checkIn, LocalDate checkOut) {
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        try {
            double occupancy = readOccupancy();
            QuoteResponse quote = pricingClient.quote(new QuoteRequest(
                    room.getType(), room.getBasePrice(), checkIn, checkOut, occupancy));
            if (quote != null && quote.getTotal() != null) {
                return quote.getTotal();
            }
            log.warn("pricing-service returned an empty quote; falling back to base rate");
        } catch (Exception ex) {
            // Degrade gracefully: a pricing outage must not stop the hotel selling rooms.
            log.warn("pricing-service unavailable, falling back to base rate: {}", ex.getMessage());
        }
        return room.getBasePrice()
                .multiply(BigDecimal.valueOf(nights))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private double readOccupancy() {
        try {
            Object value = roomClient.getOccupancy().get("occupancyRate");
            return value instanceof Number number ? number.doubleValue() : 0.5d;
        } catch (Exception ex) {
            log.warn("Could not read occupancy, assuming 0.5: {}", ex.getMessage());
            return 0.5d;
        }
    }

    private RoomDto fetchRoom(Long roomId) {
        try {
            RoomDto room = roomClient.getRoom(roomId);
            if (room == null || room.getId() == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Room " + roomId + " not found");
            }
            return room;
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            // A booking must never be written against a room we could not verify.
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "room-service is unavailable, please retry");
        }
    }

    private void setRoomStatus(Long roomId, String status) {
        try {
            roomClient.updateStatus(roomId, Map.of("status", status));
        } catch (Exception ex) {
            // The reservation is the source of truth and is already saved, so a failed
            // housekeeping update is logged for staff to correct rather than failing the call.
            log.error("Failed to set room {} to {}: {}", roomId, status, ex.getMessage());
        }
    }

    private void validateRange(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "checkIn and checkOut are required");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "checkOut must be strictly after checkIn");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "checkIn cannot be in the past");
        }
        if (ChronoUnit.DAYS.between(checkIn, checkOut) > MAX_NIGHTS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Stay cannot exceed " + MAX_NIGHTS + " nights");
        }
    }

    private void assertOwnership(Reservation reservation, String username, String role) {
        if (!isStaff(role) && !reservation.getGuestUsername().equals(username)) {
            // 404 rather than 403, so a guest cannot probe for other people's booking ids.
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found");
        }
    }

    private boolean isStaff(String role) {
        if (role == null) {
            return false;
        }
        String upper = role.toUpperCase(Locale.ROOT);
        return upper.equals("ADMIN") || upper.equals("STAFF");
    }

    private Reservation getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation " + id + " not found"));
    }

    private String generateCode() {
        return "RSV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }
}
