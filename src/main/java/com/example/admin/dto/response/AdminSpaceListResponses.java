package com.example.admin.dto.response;

import java.util.List;

public record AdminSpaceListResponses(
        List<AdminSpaceListResponse> spaces
) {
    public static AdminSpaceListResponses from(com.example.admin.client.dto.AdminSpaceListResponses spaces){
        return new AdminSpaceListResponses(
                spaces.spaces().stream()
                        .map(AdminSpaceListResponse::from)
                        .toList()
        );
    }
}
