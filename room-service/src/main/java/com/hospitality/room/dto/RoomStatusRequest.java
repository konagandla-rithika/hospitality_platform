package com.hospitality.room.dto;

import jakarta.validation.constraints.NotBlank;

public class RoomStatusRequest {

    @NotBlank(message = "status is required")
    private String status;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
