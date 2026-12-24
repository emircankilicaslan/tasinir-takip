package tr.gov.kurum.tasinir.application;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import tr.gov.kurum.tasinir.domain.*;

/** İstek ve yanıt modelleri. Varlıklar doğrudan dışarı açılmaz. */
public final class Dtos {
    private Dtos() {}

    public record PageResult<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <T> PageResult<T> of(Page<T> p) {
            return new PageResult<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
        }
    }

    public record LoginRequest(@NotBlank @Size(max = 50) String username, @NotBlank @Size(max = 72) String password) {}
    public record LoginResponse(String token, UserDto user) {}

    public record UnitDto(Long id, String code, String name) {
        static UnitDto of(Unit u) { return new UnitDto(u.getId(), u.getCode(), u.getName()); }
    }

    public record UserDto(Long id, String username, String fullName, Role role, Long unitId, String unitName) {
        static UserDto of(AppUser u) {
            return new UserDto(u.getId(), u.getUsername(), u.getFullName(), u.getRole(),
                    u.getUnit().getId(), u.getUnit().getName());
        }
    }

    public record UserRequest(
            @NotBlank @Size(min = 3, max = 50) @Pattern(regexp = "[a-z0-9._]+", message = "küçük harf, rakam, nokta, alt çizgi") String username,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Size(max = 120) String fullName,
            @NotNull Role role,
            @NotNull Long unitId) {}

    public record AssetRequest(
            @NotBlank @Size(max = 30) String tag,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 60) String category,
            @Size(max = 80) String serialNo,
            @NotNull Long unitId,
            LocalDate acquiredOn,
            LocalDate warrantyUntil) {}

    public record AssetDto(Long id, String tag, String name, String category, String serialNo, Long unitId,
                           String unitName, AssetStatus status, LocalDate acquiredOn, LocalDate warrantyUntil) {
        static AssetDto of(Asset a) {
            return new AssetDto(a.getId(), a.getTag(), a.getName(), a.getCategory(), a.getSerialNo(),
                    a.getUnit().getId(), a.getUnit().getName(), a.getStatus(), a.getAcquiredOn(), a.getWarrantyUntil());
        }
    }

    public record AssetDetail(AssetDto asset, long faultCount, List<AssignmentDto> history) {}

    public record AssignRequest(@NotNull Long userId, @Size(max = 500) String note) {}

    public record AssignmentDto(Long id, String receiptNo, Long assetId, String assetTag, String assetName,
                                String serialNo, String userName, String unitName, String assignedBy,
                                AssignmentStatus status, Instant assignedAt, Instant respondedAt,
                                Instant returnedAt, String note) {
        static AssignmentDto of(Assignment a) {
            var asset = a.getAsset();
            return new AssignmentDto(a.getId(), "ZF-%06d".formatted(a.getId()), asset.getId(), asset.getTag(),
                    asset.getName(), asset.getSerialNo(), a.getUser().getFullName(), a.getUser().getUnit().getName(),
                    a.getAssignedBy().getFullName(), a.getStatus(), a.getAssignedAt(), a.getRespondedAt(),
                    a.getReturnedAt(), a.getNote());
        }
    }

    public record RequestForm(
            @NotNull RequestType type,
            @NotNull Priority priority,
            @NotBlank @Size(max = 150) String title,
            @NotBlank @Size(max = 2000) String description,
            Long assetId) {}

    public record ResolveForm(@NotBlank @Size(max = 1000) String resolution) {}

    public record RequestDto(Long id, RequestType type, Priority priority, RequestStatus status, String title,
                             String description, Long requesterId, String requesterName, Long assetId,
                             String assetTag, String technicianName, String resolution, Instant createdAt,
                             Instant resolvedAt) {
        static RequestDto of(ServiceRequest r) {
            var asset = r.getAsset();
            var tech = r.getTechnician();
            return new RequestDto(r.getId(), r.getType(), r.getPriority(), r.getStatus(), r.getTitle(),
                    r.getDescription(), r.getRequester().getId(), r.getRequester().getFullName(),
                    asset == null ? null : asset.getId(), asset == null ? null : asset.getTag(),
                    tech == null ? null : tech.getFullName(), r.getResolution(), r.getCreatedAt(), r.getResolvedAt());
        }
    }

    public record CountRequest(@NotBlank @Size(max = 120) String name, @NotNull Long unitId) {}
    public record ScanRequest(@NotBlank @Size(max = 30) String tag) {}
    public record CountDto(Long id, String name, String unitName, boolean closed, Instant startedAt, Instant closedAt) {
        static CountDto of(StockCount c) {
            return new CountDto(c.getId(), c.getName(), c.getUnit().getName(), c.isClosed(), c.getStartedAt(), c.getClosedAt());
        }
    }
    public record CountItemDto(String tag, String name, boolean expected, Instant foundAt) {}
    public record CountDetail(CountDto count, long expected, long found, long missing, long surplus, List<CountItemDto> items) {}
}
