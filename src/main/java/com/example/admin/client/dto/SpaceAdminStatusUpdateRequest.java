package com.example.admin.client.dto;

import com.example.admin.entity.ApprovalStatus;
import com.fasterxml.jackson.annotation.JsonProperty;

public record SpaceAdminStatusUpdateRequest(
        @JsonProperty("admin_status")
        ApprovalStatus adminStatus
) {
}
