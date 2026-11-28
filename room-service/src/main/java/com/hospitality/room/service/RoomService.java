package com.hospitality.room.service;

import com.hospitality.room.dto.RoomRequest;
import com.hospitality.room.dto.RoomResponse;
import com.hospitality.room.entity.Room;
import com.hospitality.room.entity.RoomStatus;
import com.hospitality.room.entity.RoomType;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RoomService {

    private final com.hospitality.room.repository.RoomRepository roomRepository;

    public RoomService(com.hospitality.room.repository.RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> findAll(String type, String status) {
        List<Room> rooms;
        if (type != null && !type.isBlank()) {
            rooms = roomRepository.findByType(parseType(type));
        } else if (status != null && !status.isBlank()) {
            rooms = roomRepository.findByStatus(parseStatus(status));
        } else {
            rooms = roomRepository.findAll();
        }
        return rooms.stream().map(RoomResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse findById(Long id) {
        return RoomResponse.from(getOrThrow(id));
    }

    /**
     * Rooms that could in principle be sold: everything except those physically
     * out of action. Date-range conflicts are resolved by reservation-service,
     * which owns the booking calendar.
     */
    @Transactional(readOnly = true)
    public List<RoomResponse> findBookable(String type) {
        List<Room> rooms = (type == null || type.isBlank())
                ? roomRepository.findAll()
                : roomRepository.findByType(parseType(type));
        return rooms.stream()
                .filter(r -> r.getStatus() != RoomStatus.MAINTENANCE
                        && r.getStatus() != RoomStatus.OUT_OF_SERVICE)
                .map(RoomResponse::from)
                .toList();
    }

    /** Occupancy ratio in [0,1], used by pricing-service as the demand signal. */
    @Transactional(readOnly = true)
    public double currentOccupancyRate() {
        long sellable = roomRepository.countByStatusNot(RoomStatus.OUT_OF_SERVICE);
        if (sellable == 0) {
            return 0d;
        }
        long occupied = roomRepository.findByStatus(RoomStatus.OCCUPIED).size();
        return (double) occupied / (double) sellable;
    }

    @Transactional
    public RoomResponse create(RoomRequest request) {
        if (roomRepository.existsByRoomNumber(request.getRoomNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Room " + request.getRoomNumber() + " already exists");
        }
        Room room = new Room();
        apply(room, request);
        return RoomResponse.from(roomRepository.save(room));
    }

    @Transactional
    public RoomResponse update(Long id, RoomRequest request) {
        Room room = getOrThrow(id);
        if (!room.getRoomNumber().equals(request.getRoomNumber())
                && roomRepository.existsByRoomNumber(request.getRoomNumber())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Room number already in use");
        }
        apply(room, request);
        return RoomResponse.from(roomRepository.save(room));
    }

    @Transactional
    public RoomResponse changeStatus(Long id, String status) {
        Room room = getOrThrow(id);
        room.setStatus(parseStatus(status));
        return RoomResponse.from(roomRepository.save(room));
    }

    @Transactional
    public void delete(Long id) {
        Room room = getOrThrow(id);
        if (room.getStatus() == RoomStatus.OCCUPIED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot delete a room that is currently occupied");
        }
        roomRepository.delete(room);
    }

    private void apply(Room room, RoomRequest request) {
        room.setRoomNumber(request.getRoomNumber());
        room.setType(parseType(request.getType()));
        room.setBasePrice(request.getBasePrice());
        room.setCapacity(request.getCapacity());
        room.setFloorNumber(request.getFloorNumber());
        room.setAmenities(request.getAmenities());
    }

    private Room getOrThrow(Long id) {
        return roomRepository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room " + id + " not found"));
    }

    private RoomType parseType(String raw) {
        try {
            return RoomType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown room type: " + raw);
        }
    }

    private RoomStatus parseStatus(String raw) {
        try {
            return RoomStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown room status: " + raw);
        }
    }
}
