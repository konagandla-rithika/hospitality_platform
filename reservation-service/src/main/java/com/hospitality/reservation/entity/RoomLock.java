package com.hospitality.reservation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * One row per room, used purely as a lock target. Booking a room takes a
 * pessimistic write lock on its row, so two concurrent bookings for the same room
 * are serialised and the second one sees the first one's committed reservation.
 */
@Entity
@Table(name = "room_locks")
public class RoomLock {

    @Id
    @Column(name = "room_id")
    private Long roomId;

    protected RoomLock() { }

    public RoomLock(Long roomId) { this.roomId = roomId; }

    public Long getRoomId() { return roomId; }
}
