package com.hospitality.room.entity;

/**
 * Physical/housekeeping state of the room, which is separate from whether a
 * date range is booked. A room can be AVAILABLE today and still be unbookable
 * next week because a reservation covers those dates.
 */
public enum RoomStatus {
    AVAILABLE, OCCUPIED, CLEANING, MAINTENANCE, OUT_OF_SERVICE
}
