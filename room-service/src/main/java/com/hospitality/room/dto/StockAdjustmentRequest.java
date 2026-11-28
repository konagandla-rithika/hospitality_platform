package com.hospitality.room.dto;

import jakarta.validation.constraints.Min;

public class StockAdjustmentRequest {

    @Min(value = 1, message = "quantity must be at least 1")
    private int quantity;

    private String reason;

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
