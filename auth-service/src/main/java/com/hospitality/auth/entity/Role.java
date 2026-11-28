package com.hospitality.auth.entity;

/**
 * ADMIN  - full control, including inventory and room catalogue changes.
 * STAFF  - front-desk: reservations, check-in/out, inventory consumption.
 * GUEST  - can browse availability and manage only their own reservations.
 */
public enum Role {
    ADMIN, STAFF, GUEST
}
