package com.hospitality.reservation.entity;

public enum ReservationStatus {
    CONFIRMED, CHECKED_IN, CHECKED_OUT, CANCELLED, NO_SHOW;

    /** Statuses that still block the room's calendar. */
    public boolean blocksCalendar() {
        return this == CONFIRMED || this == CHECKED_IN;
    }
}
