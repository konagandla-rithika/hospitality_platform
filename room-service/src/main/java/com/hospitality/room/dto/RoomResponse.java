package com.hospitality.room.dto;

import com.hospitality.room.entity.Room;
import java.math.BigDecimal;

public class RoomResponse {

    private Long id;
    private String roomNumber;
    private String type;
    private String status;
    private BigDecimal basePrice;
    private int capacity;
    private int floorNumber;
    private String amenities;

    public static RoomResponse from(Room room) {
        RoomResponse dto = new RoomResponse();
        dto.id = room.getId();
        dto.roomNumber = room.getRoomNumber();
        dto.type = room.getType().name();
        dto.status = room.getStatus().name();
        dto.basePrice = room.getBasePrice();
        dto.capacity = room.getCapacity();
        dto.floorNumber = room.getFloorNumber();
        dto.amenities = room.getAmenities();
        return dto;
    }

    public Long getId() { return id; }
    public String getRoomNumber() { return roomNumber; }
    public String getType() { return type; }
    public String getStatus() { return status; }
    public BigDecimal getBasePrice() { return basePrice; }
    public int getCapacity() { return capacity; }
    public int getFloorNumber() { return floorNumber; }
    public String getAmenities() { return amenities; }
}
