package com.hospitality.reservation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.hospitality.reservation.client.PricingClient;
import com.hospitality.reservation.client.RoomClient;
import com.hospitality.reservation.dto.ReservationRequest;
import com.hospitality.reservation.entity.Reservation;
import com.hospitality.reservation.repository.ReservationRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class ReservationServiceTest {

    private ReservationRepository repository;
    private ReservationService service;

    @BeforeEach
    void setUp() {
        repository = mock(ReservationRepository.class);
        service = new ReservationService(repository, mock(RoomClient.class),
                mock(PricingClient.class), mock(RoomLockService.class));
    }

    @Test
    void rejectsCheckOutNotAfterCheckIn() {
        ReservationRequest request = new ReservationRequest();
        request.setRoomId(1L);
        request.setGuests(2);
        LocalDate day = LocalDate.now().plusDays(5);
        request.setCheckIn(day);
        request.setCheckOut(day);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.create(request, "guest1"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void rejectsCheckInInThePast() {
        ReservationRequest request = new ReservationRequest();
        request.setRoomId(1L);
        request.setGuests(2);
        request.setCheckIn(LocalDate.now().minusDays(1));
        request.setCheckOut(LocalDate.now().plusDays(2));

        assertThrows(ResponseStatusException.class, () -> service.create(request, "guest1"));
    }

    @Test
    void guestCannotReadSomeoneElsesReservation() {
        Reservation reservation = new Reservation();
        reservation.setGuestUsername("alice");
        when(repository.findById(9L)).thenReturn(Optional.of(reservation));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.findOne(9L, "mallory", "GUEST"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
