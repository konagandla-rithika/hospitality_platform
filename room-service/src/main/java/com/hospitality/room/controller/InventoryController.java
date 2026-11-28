package com.hospitality.room.controller;

import com.hospitality.room.dto.InventoryItemRequest;
import com.hospitality.room.dto.InventoryItemResponse;
import com.hospitality.room.dto.StockAdjustmentRequest;
import com.hospitality.room.dto.StockMovementResponse;
import com.hospitality.room.service.InventoryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public List<InventoryItemResponse> list(@RequestParam(required = false) String category) {
        return inventoryService.findAll(category);
    }

    @GetMapping("/low-stock")
    public List<InventoryItemResponse> lowStock() {
        return inventoryService.findLowStock();
    }

    @GetMapping("/{id}")
    public InventoryItemResponse get(@PathVariable Long id) {
        return inventoryService.findById(id);
    }

    @GetMapping("/{id}/movements")
    public List<StockMovementResponse> movements(@PathVariable Long id) {
        return inventoryService.movements(id);
    }

    @PostMapping
    public ResponseEntity<InventoryItemResponse> create(@Valid @RequestBody InventoryItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.create(request));
    }

    @PostMapping("/{id}/receive")
    public InventoryItemResponse receive(@PathVariable Long id,
                                         @Valid @RequestBody StockAdjustmentRequest request,
                                         @RequestHeader(value = "X-User-Name", defaultValue = "system") String actor) {
        return inventoryService.receive(id, request.getQuantity(), request.getReason(), actor);
    }

    @PostMapping("/{id}/consume")
    public InventoryItemResponse consume(@PathVariable Long id,
                                         @Valid @RequestBody StockAdjustmentRequest request,
                                         @RequestHeader(value = "X-User-Name", defaultValue = "system") String actor) {
        return inventoryService.consume(id, request.getQuantity(), request.getReason(), actor);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        inventoryService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
