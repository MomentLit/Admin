# Service Overview

## Service Name

Admin

## Service Responsibility

Admin-only moderation of spaces: approving or rejecting spaces that are pending review, plus admin-only read access to the space list (excluding soft-deleted spaces) and space detail through the Space service's internal API. This service does not own space creation, update, deletion, image, or schedule behavior.

## Technology Stack

- Language: Java 21
- Framework: Spring Boot 4.1.0
- Build Tool: Gradle
- Data access: no direct database access; space data is read and mutated through the Space service's internal API via `RestClient` (`SpaceClient`)
- Other: Lombok. JWT (`io.jsonwebtoken:jjwt`) and Spring Security (stateless, no session) are used for authentication/authorization.

## Main Package Structure

- Main package: `com.example.admin`
- Controller: `AdminController` handles the four visible APIs: `GET /admin/spaces`, `GET /admin/spaces/{space-id}`, `PATCH /admin/spaces/{space-id}/approve`, and `PATCH /admin/spaces/{space-id}/reject`.
- Service: `AdminService` owns use-case orchestration for space list/detail lookup and approval/rejection (`synchronized` on each write method, plain methods for reads; no `@Transactional` since there is no local persistence).
- Client: `SpaceClient` under `client` calls the Space service's internal API (`space-service.base-url`) with `RestClient`, forwarding the caller's `Authorization` header; its request/response records are under `client.dto` and mirror the Space service's DTOs, using `@JsonProperty` snake_case mappings to match the Space service's JSON contract.
- DTO: response records are under `dto.response` (`AdminSpaceResponse`, `AdminSpaceListResponses`/`AdminSpaceListResponse`, `AdminSpaceDetailResponse`, `AddressResponse`) and serialize camelCase field names; list/detail records map from the same-named `client.dto` records via static `from` factories. `ApiResponse<T>` (record with `message`, `data`, plus a static `fail(message)` factory) under `global.dto` wraps responses; it has no HTTP status field, so status is set separately on `ResponseEntity`.
- Entity/domain: `ApprovalStatus` and `Role` enums under `entity`. No JPA entities or repositories exist in this service.
- Global: `global.exception` (custom exception hierarchy and `GlobalExceptionHandler`), `global.security` (`JwtFilter`, `JwtProvider`, `UserPrincipal`), `global.config` (`SecurityConfig`), `global.util` (`ResponseUtil`).

## Main Domains

- `Space`: owned by the Space service; this service only reads and mutates its `adminStatus` through `SpaceClient`.
- `ApprovalStatus`: `PENDING`, `APPROVED`, `REJECTED`.
- `Role`: `ADMIN`, `USER`.

No `SpaceImage` or `SpaceSchedule` entities exist in this service.

## Main Features

- List all spaces excluding soft-deleted ones: only allowed when the authenticated role is `ADMIN`; read through the Space service's internal API without filters or pagination.
- Look up one space detail by id: same authorization; soft-deleted or missing spaces yield `SpaceNotFoundException`.
- Approve a pending space: only allowed when the authenticated role is `ADMIN` and the space's `adminStatus` is `PENDING`; sets it to `APPROVED`.
- Reject a pending space: same authorization and precondition, sets `adminStatus` to `REJECTED`.
- Approve/reject are idempotency-guarded: re-approving/rejecting a space that is no longer `PENDING` throws `PreconditionFailedException`.

## Main APIs

- `GET /admin/spaces` — lists all non-deleted spaces, returns `200` with `ApiResponse<AdminSpaceListResponses>`.
- `GET /admin/spaces/{space-id}` — returns one space detail, returns `200` with `ApiResponse<AdminSpaceDetailResponse>`.
- `PATCH /admin/spaces/{space-id}/approve` — approves a pending space, returns `202` with `ApiResponse<AdminSpaceResponse>`.
- `PATCH /admin/spaces/{space-id}/reject` — rejects a pending space, returns `202` with `ApiResponse<AdminSpaceResponse>`.

Full details are in `API_SPEC.yaml`.

## Data Access Structure

- No direct database access. `SpaceClient` reads the non-deleted space list via `GET /internal/spaces`, one space detail via `GET /internal/spaces/{spaceId}`, a space's `adminStatus` via `GET /internal/spaces/{spaceId}/admin-status`, and mutates the status via `PATCH /internal/spaces/{spaceId}/admin-status` on the Space service, forwarding the caller's JWT in the `Authorization` header.
- The Space service must expose these internal endpoints; their contract is defined by the `client.dto` records `AdminSpaceListResponses`/`AdminSpaceListResponse`, `AdminSpaceDetailResponse`, `AddressResponse`, `SpaceAdminStatusResponse` (`spaceId`, `adminStatus`), and `SpaceAdminStatusUpdateRequest` (`adminStatus`). All of them use `@JsonProperty` snake_case mappings because the Space service serializes snake_case JSON.

## Exception Handling

`AdminService` and `SpaceClient` throw project-specific unchecked exceptions rooted at `AdminException extends RuntimeException`, mapped to HTTP responses by `global.exception.GlobalExceptionHandler` (`@RestControllerAdvice`) using `ApiResponse.fail`:

- `ForbiddenException` — authenticated role is not `ADMIN`; mapped to `403` with `[ERROR: Admin/Forbidden]`.
- `SpaceNotFoundException` — space id does not exist or the space is soft-deleted; mapped to `404` with `[ERROR: Space/NotFound]`.
- `PreconditionFailedException` — space `adminStatus` is not `PENDING`; mapped to `412` with `[ERROR: Admin/PreconditionFailed]`.
- Any other `AdminException` — mapped to `500` with `[ERROR: Admin/?]`.
- Any other `Exception` — mapped to `500` with `[ERROR: ?/?]` and a generic message.

## Test Structure

Only `AdminApplicationTests` context load test is visible.

## API Documentation

This service uses `API_SPEC.yaml` as the main API specification.
When API behavior changes, `API_SPEC.yaml` must be updated in the same PR.

## Development Notes

- Preserve the current single-module service structure.
- Follow the existing package and naming conventions.
- Keep controller, service, repository, entity, and DTO responsibilities separate where those layers exist.
- Do not add cross-service behavior (space CRUD, images, schedules) unless it is visible in code or explicitly specified by an Issue.
- If implementation changes API behavior, update `API_SPEC.yaml` in the same PR.

## Needs Confirmation

- `SecurityConfig` only defines request matchers for `/spaces*` paths (public reads plus authenticated mutations); no matcher covers `/admin/spaces/**`, so these endpoints fall through to the trailing `anyRequest().permitAll()` rule. Whether `AdminController` endpoints are intentionally left to be guarded only by the in-service `Role.ADMIN` check (rather than by Spring Security) needs confirmation.
- `AdminController` reads `principal.role()` from `@AuthenticationPrincipal UserPrincipal` without a null check; an unauthenticated request (no/invalid JWT) would hit a `NullPointerException` (now surfaced as a controlled `500` by `GlobalExceptionHandler`) instead of a `401/403` response. Needs confirmation whether this is acceptable given the matcher behavior above.
- `PreconditionFailedException` maps to `412` here while the Space service maps the same situation to `400` (`BadRequestException`); whether the two services should use the same status code is Needs confirmation.
- Whether `UserRepository` is intended for future admin features (e.g., role lookup from the database instead of the JWT claim) is Needs confirmation.
- Whether admin approve/reject actions should be audited/logged is not visible in code.
