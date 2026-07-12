package com.example.admin.client.dto;

import com.example.admin.entity.ApprovalStatus;
import com.fasterxml.jackson.annotation.JsonProperty;

public record SpaceAdminStatusResponse(
        @JsonProperty("space_id")
        Long spaceId,

        @JsonProperty("admin_status")
        ApprovalStatus adminStatus
) {
}
