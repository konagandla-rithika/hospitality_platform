package com.hospitality.room.repository;

import com.hospitality.room.entity.InventoryItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {

    Optional<InventoryItem> findBySku(String sku);

    boolean existsBySku(String sku);

    List<InventoryItem> findByCategoryIgnoreCase(String category);

    @Query("select i from InventoryItem i where i.quantityOnHand <= i.reorderLevel")
    List<InventoryItem> findLowStockItems();
}
