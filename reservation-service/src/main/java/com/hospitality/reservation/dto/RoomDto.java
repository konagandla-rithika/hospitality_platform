package com.hospitality.reservation.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;

/** Local view of the room-service contract. Extra fields are ignored so that
 *  room-service can add fields without breaking this consumer. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RoomDto {

    private Long id;
    private String roomNumber;
    private String type;
    private String status;
    private BigDecimal basePrice;
    private int capacity;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
}
