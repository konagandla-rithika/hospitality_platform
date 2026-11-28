package com.hospitality.room.dto;

import com.hospitality.room.entity.StockMovement;
import java.time.Instant;

public class StockMovementResponse {

    private Long id;
    private Long itemId;
    private String type;
    private int quantity;
    private int balanceAfter;
    private String reason;
    private String performedBy;
    private Instant occurredAt;

    public static StockMovementResponse from(StockMovement m) {
        StockMovementResponse r = new StockMovementResponse();
        r.id = m.getId();
        r.itemId = m.getItem().getId();
        r.type = m.getType().name();
        r.quantity = m.getQuantity();
        r.balanceAfter = m.getBalanceAfter();
        r.reason = m.getReason();
        r.performedBy = m.getPerformedBy();
        r.occurredAt = m.getOccurredAt();
        return r;
    }

    public Long getId() { return id; }
    public Long getItemId() { return itemId; }
    public String getType() { return type; }
    public int getQuantity() { return quantity; }
    public int getBalanceAfter() { return balanceAfter; }
    public String getReason() { return reason; }
    public String getPerformedBy() { return performedBy; }
    public Instant getOccurredAt() { return occurredAt; }
}
