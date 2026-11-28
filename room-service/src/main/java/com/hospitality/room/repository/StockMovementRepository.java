package com.hospitality.room.repository;

import com.hospitality.room.entity.StockMovement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    @Query("select m from StockMovement m where m.item.id = :itemId order by m.occurredAt desc")
    List<StockMovement> findByItemIdOrderByOccurredAtDesc(@Param("itemId") Long itemId);

    @Modifying
    @Query("delete from StockMovement m where m.item.id = :itemId")
    void deleteByItemId(@Param("itemId") Long itemId);
}
