package com.hospitality.room.repository;

import com.hospitality.room.entity.Room;
import com.hospitality.room.entity.RoomStatus;
import com.hospitality.room.entity.RoomType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {
    Optional<Room> findByRoomNumber(String roomNumber);
    boolean existsByRoomNumber(String roomNumber);
    List<Room> findByType(RoomType type);
    List<Room> findByStatus(RoomStatus status);
    List<Room> findByTypeAndStatusNot(RoomType type, RoomStatus status);
    long countByStatusNot(RoomStatus status);
}
