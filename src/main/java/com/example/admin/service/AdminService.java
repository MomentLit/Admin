package com.example.admin.service;

import com.example.admin.client.SpaceClient;
import com.example.admin.client.dto.SpaceAdminStatusResponse;
import com.example.admin.dto.response.AdminSpaceDetailResponse;
import com.example.admin.dto.response.AdminSpaceListResponses;
import com.example.admin.dto.response.AdminSpaceResponse;
import com.example.admin.entity.ApprovalStatus;
import com.example.admin.entity.Role;
import com.example.admin.global.exception.ForbiddenException;
import com.example.admin.global.exception.PreconditionFailedException;
import org.springframework.stereotype.Service;
import lombok.*;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final SpaceClient spaceClient;

    public AdminSpaceListResponses adminSpaceList(
            String authenticatedRole, String authorization
    ){
        if (!Role.ADMIN.name().equals(authenticatedRole)){
            throw new ForbiddenException("관리자만 가능합니다");
        }
        return AdminSpaceListResponses.from(spaceClient.getAdminSpaces(authorization));
    }

    public AdminSpaceDetailResponse adminSpaceDetail(
            Long spaceId, String authenticatedRole, String authorization
    ){
        if (!Role.ADMIN.name().equals(authenticatedRole)){
            throw new ForbiddenException("관리자만 가능합니다");
        }
        return AdminSpaceDetailResponse.from(spaceClient.getAdminSpace(spaceId, authorization));
    }

    public synchronized AdminSpaceResponse adminSpaceApprove(
            Long spaceId, String authenticatedRole, String authorization
    ){
        if (!Role.ADMIN.name().equals(authenticatedRole)){
            throw new ForbiddenException("관리자만 가능합니다");
        }
        SpaceAdminStatusResponse space = spaceClient.getAdminStatus(spaceId, authorization);
        if (!space.adminStatus().equals(ApprovalStatus.PENDING)){
            throw new PreconditionFailedException("이미 승인됐거나 거절되었습니다");
        }
        spaceClient.updateAdminStatus(spaceId, ApprovalStatus.APPROVED, authorization);
        return AdminSpaceResponse.from(spaceId);
    }

    public synchronized AdminSpaceResponse adminSpaceReject(
            Long spaceId, String authenticatedRole, String authorization
    ){
        if (!authenticatedRole.equals(Role.ADMIN.name())){
            throw new ForbiddenException("관리자만 가능합니다");
        }
        SpaceAdminStatusResponse space = spaceClient.getAdminStatus(spaceId, authorization);
        if (!space.adminStatus().equals(ApprovalStatus.PENDING)){
            throw new PreconditionFailedException("이미 승인됐거나 거절되었습니다");
        }
        spaceClient.updateAdminStatus(spaceId, ApprovalStatus.REJECTED, authorization);
        return AdminSpaceResponse.from(spaceId);
    }
}
