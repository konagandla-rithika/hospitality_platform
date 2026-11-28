package com.hospitality.reservation.repository;

import com.hospitality.reservation.entity.RoomLock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoomLockRepository extends JpaRepository<RoomLock, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from RoomLock l where l.roomId = :roomId")
    Optional<RoomLock> lockByRoomId(@Param("roomId") Long roomId);
}
