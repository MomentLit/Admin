# Service Overview

## Service Name

Admin

## Service Responsibility

Admin-only moderation of spaces: approving or rejecting spaces that are pending review. This service does not own space creation, listing, update, deletion, image, or schedule behavior.

## Technology Stack

- Language: Java 21
- Framework: Spring Boot 4.1.0
- Build Tool: Gradle
- Data access: no direct database access; space data is read and mutated through the Space service's internal API via `RestClient` (`SpaceClient`)
- Other: Lombok. JWT (`io.jsonwebtoken:jjwt`) and Spring Security (stateless, no session) are used for authentication/authorization.

## Main Package Structure

- Main package: `com.example.admin`
- Controller: `AdminController` handles the two visible `/admin/spaces/{space-id}/approve` and `/admin/spaces/{space-id}/reject` APIs.
- Service: `AdminService` owns use-case orchestration for space approval/rejection (`synchronized` on each write method; no `@Transactional` since there is no local persistence).
- Client: `SpaceClient` under `client` calls the Space service's internal API (`space-service.base-url`) with `RestClient`, forwarding the caller's `Authorization` header; its request/response records are under `client.dto`.
- DTO: `AdminSpaceResponse` (record with `spaceId`) is under `dto.response`. `ApiResponse<T>` (record with `message`, `data`) under `global.dto` wraps responses; it has no HTTP status field, so status is set separately on `ResponseEntity`.
- Entity/domain: `ApprovalStatus` and `Role` enums under `entity`. No JPA entities or repositories exist in this service.
- Global: `global.exception` (custom exception hierarchy), `global.security` (`JwtFilter`, `JwtProvider`, `UserPrincipal`), `global.config` (`SecurityConfig`), `global.util` (`ResponseUtil`).

## Main Domains

- `Space`: owned by the Space service; this service only reads and mutates its `adminStatus` through `SpaceClient`.
- `ApprovalStatus`: `PENDING`, `APPROVED`, `REJECTED`.
- `Role`: `ADMIN`, `USER`.

No `SpaceImage` or `SpaceSchedule` entities exist in this service.

## Main Features

- Approve a pending space: only allowed when the authenticated role is `ADMIN` and the space's `adminStatus` is `PENDING`; sets it to `APPROVED`.
- Reject a pending space: same authorization and precondition, sets `adminStatus` to `REJECTED`.
- Both actions are idempotency-guarded: re-approving/rejecting a space that is no longer `PENDING` throws `PreconditionFailedException`.

## Main APIs

- `PATCH /admin/spaces/{space-id}/approve` — approves a pending space, returns `202` with `ApiResponse<AdminSpaceResponse>`.
- `PATCH /admin/spaces/{space-id}/reject` — rejects a pending space, returns `202` with `ApiResponse<AdminSpaceResponse>`.

Full details are in `API_SPEC.yaml`.

## Data Access Structure

- No direct database access. `SpaceClient` reads a space's `adminStatus` via `GET /internal/spaces/{spaceId}/admin-status` and mutates it via `PATCH /internal/spaces/{spaceId}/admin-status` on the Space service, forwarding the caller's JWT in the `Authorization` header.
- The Space service must expose these internal endpoints; their contract is defined by `client.dto.SpaceAdminStatusResponse` (`spaceId`, `adminStatus`) and `client.dto.SpaceAdminStatusUpdateRequest` (`adminStatus`).

## Exception Handling

`AdminService` throws project-specific unchecked exceptions rooted at `AdminException extends RuntimeException`:

- `ForbiddenException` — authenticated role is not `ADMIN`.
- `SpaceNotFoundException` — space id does not exist.
- `PreconditionFailedException` — space `adminStatus` is not `PENDING`.

No `@ControllerAdvice` or global exception response mapper is visible, so HTTP status mapping for these exceptions is Needs confirmation.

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
- `AdminService` reads `principal.role()` from `@AuthenticationPrincipal UserPrincipal` without a null check; an unauthenticated request (no/invalid JWT) would hit a `NullPointerException` instead of a controlled 401/403 response. Needs confirmation whether this is acceptable given the matcher behavior above.
- HTTP status codes for `ForbiddenException`, `SpaceNotFoundException`, and `PreconditionFailedException` are Needs confirmation since no exception handler is visible.
- Whether `UserRepository` is intended for future admin features (e.g., role lookup from the database instead of the JWT claim) is Needs confirmation.
- Whether admin approve/reject actions should be audited/logged is not visible in code.
