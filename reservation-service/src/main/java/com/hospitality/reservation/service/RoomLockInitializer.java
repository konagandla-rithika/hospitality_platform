package com.hospitality.reservation.service;

import com.hospitality.reservation.entity.RoomLock;
import com.hospitality.reservation.repository.RoomLockRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Creates the lock row in its own short transaction (separate bean so the proxy applies). */
@Component
public class RoomLockInitializer {

    private final RoomLockRepository repository;

    public RoomLockInitializer(RoomLockRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void ensureExists(Long roomId) {
        if (!repository.existsById(roomId)) {
            repository.saveAndFlush(new RoomLock(roomId));
        }
    }
}
