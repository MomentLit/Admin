package com.example.admin.client.dto;

import com.example.admin.entity.ApprovalStatus;

public record SpaceAdminStatusResponse(
        Long spaceId, ApprovalStatus adminStatus
) {
}
