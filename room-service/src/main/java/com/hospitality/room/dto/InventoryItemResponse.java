package com.hospitality.room.dto;

import com.hospitality.room.entity.InventoryItem;
import java.math.BigDecimal;

public class InventoryItemResponse {

    private Long id;
    private String sku;
    private String name;
    private String category;
    private int quantityOnHand;
    private int reorderLevel;
    private String unitOfMeasure;
    private BigDecimal unitCost;
    private BigDecimal stockValue;
    private boolean lowStock;

    public static InventoryItemResponse from(InventoryItem item) {
        InventoryItemResponse dto = new InventoryItemResponse();
        dto.id = item.getId();
        dto.sku = item.getSku();
        dto.name = item.getName();
        dto.category = item.getCategory();
        dto.quantityOnHand = item.getQuantityOnHand();
        dto.reorderLevel = item.getReorderLevel();
        dto.unitOfMeasure = item.getUnitOfMeasure();
        dto.unitCost = item.getUnitCost();
        dto.stockValue = item.getUnitCost().multiply(BigDecimal.valueOf(item.getQuantityOnHand()));
        dto.lowStock = item.isLowStock();
        return dto;
    }

    public Long getId() { return id; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getQuantityOnHand() { return quantityOnHand; }
    public int getReorderLevel() { return reorderLevel; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public BigDecimal getUnitCost() { return unitCost; }
    public BigDecimal getStockValue() { return stockValue; }
    public boolean isLowStock() { return lowStock; }
}
