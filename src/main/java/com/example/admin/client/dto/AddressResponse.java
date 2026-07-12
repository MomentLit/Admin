package com.example.admin.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record AddressResponse(
        String sido,

        String sigungu,

        @JsonProperty("eup_myeon_dong")
        String eupMyeonDong,

        @JsonProperty("road_address")
        String roadAddress,

        @JsonProperty("jibun_address")
        String jibunAddress,

        @JsonProperty("detail_address")
        String detailAddress,

        @JsonProperty("postal_code")
        String postalCode,

        BigDecimal lat,

        BigDecimal lng
) {
}
