package com.hospitality.room.service;

import com.hospitality.room.dto.InventoryItemRequest;
import com.hospitality.room.dto.InventoryItemResponse;
import com.hospitality.room.dto.StockMovementResponse;
import com.hospitality.room.entity.InventoryItem;
import com.hospitality.room.entity.StockMovement;
import com.hospitality.room.repository.InventoryItemRepository;
import com.hospitality.room.repository.StockMovementRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InventoryService {

    private final InventoryItemRepository itemRepository;
    private final StockMovementRepository movementRepository;

    public InventoryService(InventoryItemRepository itemRepository,
                            StockMovementRepository movementRepository) {
        this.itemRepository = itemRepository;
        this.movementRepository = movementRepository;
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> findAll(String category) {
        List<InventoryItem> items = (category == null || category.isBlank())
                ? itemRepository.findAll()
                : itemRepository.findByCategoryIgnoreCase(category);
        return items.stream().map(InventoryItemResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> findLowStock() {
        return itemRepository.findLowStockItems().stream().map(InventoryItemResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public InventoryItemResponse findById(Long id) {
        return InventoryItemResponse.from(getOrThrow(id));
    }

    @Transactional
    public InventoryItemResponse create(InventoryItemRequest request) {
        if (itemRepository.existsBySku(request.getSku())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "SKU " + request.getSku() + " already exists");
        }
        InventoryItem item = new InventoryItem();
        item.setSku(request.getSku());
        item.setName(request.getName());
        item.setCategory(request.getCategory());
        item.setQuantityOnHand(request.getQuantityOnHand());
        item.setReorderLevel(request.getReorderLevel());
        item.setUnitOfMeasure(request.getUnitOfMeasure());
        item.setUnitCost(request.getUnitCost());
        item.setUpdatedAt(Instant.now());
        InventoryItem saved = itemRepository.save(item);
        record(saved, StockMovement.MovementType.RECEIPT, saved.getQuantityOnHand(),
                "Initial stock", "system");
        return InventoryItemResponse.from(saved);
    }

    /** Stock in: deliveries from suppliers. */
    @Transactional
    public InventoryItemResponse receive(Long id, int quantity, String reason, String actor) {
        InventoryItem item = getOrThrow(id);
        item.setQuantityOnHand(item.getQuantityOnHand() + quantity);
        item.setUpdatedAt(Instant.now());
        InventoryItem saved = itemRepository.save(item);
        record(saved, StockMovement.MovementType.RECEIPT, quantity, reason, actor);
        return InventoryItemResponse.from(saved);
    }

    /**
     * Stock out: housekeeping or a guest consumes an item.
     * Rejected rather than allowed to go negative - the whole point of inventory
     * control is that the recorded balance stays physically meaningful.
     */
    @Transactional
    public InventoryItemResponse consume(Long id, int quantity, String reason, String actor) {
        InventoryItem item = getOrThrow(id);
        if (quantity > item.getQuantityOnHand()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Insufficient stock for " + item.getSku() + ": requested " + quantity
                            + ", available " + item.getQuantityOnHand());
        }
        item.setQuantityOnHand(item.getQuantityOnHand() - quantity);
        item.setUpdatedAt(Instant.now());
        InventoryItem saved = itemRepository.save(item);
        record(saved, StockMovement.MovementType.CONSUMPTION, -quantity, reason, actor);
        return InventoryItemResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> movements(Long itemId) {
        getOrThrow(itemId);
        return movementRepository.findByItemIdOrderByOccurredAtDesc(itemId).stream()
                .map(StockMovementResponse::from).toList();
    }

    @Transactional
    public void delete(Long id) {
        InventoryItem item = getOrThrow(id);
        // Movements reference the item by foreign key, so they go with it.
        movementRepository.deleteByItemId(id);
        itemRepository.delete(item);
    }

    private void record(InventoryItem item, StockMovement.MovementType type,
                        int delta, String reason, String actor) {
        StockMovement movement = new StockMovement();
        movement.setItem(item);
        movement.setType(type);
        movement.setQuantity(delta);
        movement.setBalanceAfter(item.getQuantityOnHand());
        movement.setReason(reason);
        movement.setPerformedBy(actor);
        movementRepository.save(movement);
    }

    private InventoryItem getOrThrow(Long id) {
        return itemRepository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inventory item " + id + " not found"));
    }
}
