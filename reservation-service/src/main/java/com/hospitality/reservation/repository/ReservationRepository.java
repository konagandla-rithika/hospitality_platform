package com.hospitality.reservation.repository;

import com.hospitality.reservation.entity.Reservation;
import com.hospitality.reservation.entity.ReservationStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    Optional<Reservation> findByReservationCode(String code);

    List<Reservation> findByGuestUsernameOrderByCheckInDesc(String guestUsername);

    List<Reservation> findByStatus(ReservationStatus status);

    /**
     * Half-open interval overlap test: [checkIn, checkOut).
     * Two stays clash when existing.checkIn < requested.checkOut
     * AND existing.checkOut > requested.checkIn, so a same-day
     * check-out/check-in pair is correctly treated as no clash.
     */
    @Query("""
           select r from Reservation r
           where r.roomId = :roomId
             and r.status in :activeStatuses
             and r.checkIn < :checkOut
             and r.checkOut > :checkIn
           """)
    List<Reservation> findOverlapping(@Param("roomId") Long roomId,
                                      @Param("checkIn") LocalDate checkIn,
                                      @Param("checkOut") LocalDate checkOut,
                                      @Param("activeStatuses") List<ReservationStatus> activeStatuses);

    @Query("""
           select distinct r.roomId from Reservation r
           where r.status in :activeStatuses
             and r.checkIn < :checkOut
             and r.checkOut > :checkIn
           """)
    List<Long> findBookedRoomIds(@Param("checkIn") LocalDate checkIn,
                                 @Param("checkOut") LocalDate checkOut,
                                 @Param("activeStatuses") List<ReservationStatus> activeStatuses);
}
