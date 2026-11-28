package com.hospitality.reservation.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;

public class QuoteRequest {

    private String roomType;
    private BigDecimal basePrice;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate checkIn;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate checkOut;

    private double occupancyRate;

    public QuoteRequest() {
    }

    public QuoteRequest(String roomType, BigDecimal basePrice, LocalDate checkIn,
                        LocalDate checkOut, double occupancyRate) {
        this.roomType = roomType;
        this.basePrice = basePrice;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.occupancyRate = occupancyRate;
    }

    public String getRoomType() { return roomType; }
    public void setRoomType(String roomType) { this.roomType = roomType; }

    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }

    public LocalDate getCheckIn() { return checkIn; }
    public void setCheckIn(LocalDate checkIn) { this.checkIn = checkIn; }

    public LocalDate getCheckOut() { return checkOut; }
    public void setCheckOut(LocalDate checkOut) { this.checkOut = checkOut; }

    public double getOccupancyRate() { return occupancyRate; }
    public void setOccupancyRate(double occupancyRate) { this.occupancyRate = occupancyRate; }
}
