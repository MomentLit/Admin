package com.example.admin.dto.response;

import java.math.BigDecimal;

public record AddressResponse(
        String sido,
        String sigungu,
        String eupMyeonDong,
        String roadAddress,
        String jibunAddress,
        String detailAddress,
        String postalCode,
        BigDecimal lat,
        BigDecimal lng
) {
    public static AddressResponse from(com.example.admin.client.dto.AddressResponse address){
        return new AddressResponse(
                address.sido(),
                address.sigungu(),
                address.eupMyeonDong(),
                address.roadAddress(),
                address.jibunAddress(),
                address.detailAddress(),
                address.postalCode(),
                address.lat(),
                address.lng()
        );
    }
}
