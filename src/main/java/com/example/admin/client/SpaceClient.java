package com.example.admin.client;

import com.example.admin.client.dto.AdminSpaceDetailResponse;
import com.example.admin.client.dto.AdminSpaceListResponses;
import com.example.admin.client.dto.SpaceAdminStatusResponse;
import com.example.admin.client.dto.SpaceAdminStatusUpdateRequest;
import com.example.admin.entity.ApprovalStatus;
import com.example.admin.global.exception.SpaceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Component
public class SpaceClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(10);

    private final RestClient restClient;

    public SpaceClient(
            @Value("${space-service.base-url}") String baseUrl
    ) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder()
                        .connectTimeout(CONNECT_TIMEOUT)
                        .build()
        );
        requestFactory.setReadTimeout(READ_TIMEOUT);
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public AdminSpaceListResponses getAdminSpaces(String authorization) {
        AdminSpaceListResponses response = restClient.get()
                .uri("/internal/spaces")
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .body(AdminSpaceListResponses.class);

        if (response == null) {
            throw new SpaceNotFoundException("공간을 찾을 수 없습니다");
        }

        return response;
    }

    public AdminSpaceDetailResponse getAdminSpace(Long spaceId, String authorization) {
        AdminSpaceDetailResponse response = restClient.get()
                .uri("/internal/spaces/{spaceId}", spaceId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .onStatus(status -> status.value() == 404, (request, res) -> {
                    throw new SpaceNotFoundException("공간을 찾을 수 없습니다");
                })
                .body(AdminSpaceDetailResponse.class);

        if (response == null) {
            throw new SpaceNotFoundException("공간을 찾을 수 없습니다");
        }

        return response;
    }

    public SpaceAdminStatusResponse getAdminStatus(Long spaceId, String authorization) {
        SpaceAdminStatusResponse response = restClient.get()
                .uri("/internal/spaces/{spaceId}/admin-status", spaceId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .onStatus(status -> status.value() == 404, (request, res) -> {
                    throw new SpaceNotFoundException("공간을 찾을 수 없습니다");
                })
                .body(SpaceAdminStatusResponse.class);

        if (response == null) {
            throw new SpaceNotFoundException("공간을 찾을 수 없습니다");
        }

        return response;
    }

    public void updateAdminStatus(Long spaceId, ApprovalStatus adminStatus, String authorization) {
        restClient.patch()
                .uri("/internal/spaces/{spaceId}/admin-status", spaceId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new SpaceAdminStatusUpdateRequest(adminStatus))
                .retrieve()
                .onStatus(status -> status.value() == 404, (request, res) -> {
                    throw new SpaceNotFoundException("공간을 찾을 수 없습니다");
                })
                .toBodilessEntity();
    }
}
