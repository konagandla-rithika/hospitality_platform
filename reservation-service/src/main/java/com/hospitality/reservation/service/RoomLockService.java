package com.hospitality.reservation.service;

import com.hospitality.reservation.repository.RoomLockRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Takes the per-room write lock for the remainder of the caller's transaction. */
@Component
public class RoomLockService {

    private final RoomLockRepository repository;
    private final RoomLockInitializer initializer;

    public RoomLockService(RoomLockRepository repository, RoomLockInitializer initializer) {
        this.repository = repository;
        this.initializer = initializer;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lock(Long roomId) {
        if (repository.lockByRoomId(roomId).isPresent()) {
            return;
        }
        try {
            initializer.ensureExists(roomId);
        } catch (RuntimeException raced) {
            // Another request created the row first; that is fine, we lock it below.
        }
        repository.lockByRoomId(roomId).orElseThrow(
                () -> new IllegalStateException("Could not lock room " + roomId));
    }
}
