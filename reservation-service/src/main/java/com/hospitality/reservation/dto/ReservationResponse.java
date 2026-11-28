package com.hospitality.reservation.dto;

import com.hospitality.reservation.entity.Reservation;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class ReservationResponse {

    private Long id;
    private String reservationCode;
    private String guestUsername;
    private Long roomId;
    private String roomNumber;
    private String roomType;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private int guests;
    private String status;
    private BigDecimal totalAmount;
    private Instant createdAt;

    public static ReservationResponse from(Reservation r) {
        ReservationResponse dto = new ReservationResponse();
        dto.id = r.getId();
        dto.reservationCode = r.getReservationCode();
        dto.guestUsername = r.getGuestUsername();
        dto.roomId = r.getRoomId();
        dto.roomNumber = r.getRoomNumber();
        dto.roomType = r.getRoomType();
        dto.checkIn = r.getCheckIn();
        dto.checkOut = r.getCheckOut();
        dto.guests = r.getGuests();
        dto.status = r.getStatus().name();
        dto.totalAmount = r.getTotalAmount();
        dto.createdAt = r.getCreatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public String getReservationCode() { return reservationCode; }
    public String getGuestUsername() { return guestUsername; }
    public Long getRoomId() { return roomId; }
    public String getRoomNumber() { return roomNumber; }
    public String getRoomType() { return roomType; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
    public int getGuests() { return guests; }
    public String getStatus() { return status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public Instant getCreatedAt() { return createdAt; }
}
