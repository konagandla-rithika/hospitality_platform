package com.hospitality.gateway.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RouteAuthorizationTest {

    private final RouteAuthorization rules = new RouteAuthorization();

    @Test
    void guestCannotCreateRooms() {
        assertFalse(rules.isAllowed("POST", "/api/rooms", "GUEST"));
        assertTrue(rules.isAllowed("POST", "/api/rooms", "ADMIN"));
    }

    @Test
    void staffMayChangeRoomStatusButNotEditRooms() {
        assertTrue(rules.isAllowed("PUT", "/api/rooms/3/status", "STAFF"));
        assertFalse(rules.isAllowed("PUT", "/api/rooms/3", "STAFF"));
    }

    @Test
    void inventoryIsBackOfHouseOnly() {
        assertFalse(rules.isAllowed("GET", "/api/inventory", "GUEST"));
        assertTrue(rules.isAllowed("POST", "/api/inventory/1/consume", "STAFF"));
    }

    @Test
    void checkInNeedsStaffAndGuestsCanStillBook() {
        assertFalse(rules.isAllowed("POST", "/api/reservations/5/check-in", "GUEST"));
        assertTrue(rules.isAllowed("POST", "/api/reservations", "GUEST"));
    }

    @Test
    void missingRoleIsDenied() {
        assertFalse(rules.isAllowed("GET", "/api/rooms", null));
    }
}
