package tr.gov.kurum.tasinir.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Getter
@Entity
@Table(name = "requests")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ServiceRequest extends SoftDeletable implements Audited {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING) private RequestType type;
    @Enumerated(EnumType.STRING) private Priority priority;
    @Enumerated(EnumType.STRING) private RequestStatus status;
    private String title;
    private String description;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private AppUser requester;
    @ManyToOne(fetch = FetchType.LAZY)
    private Asset asset;
    @ManyToOne(fetch = FetchType.LAZY)
    private AppUser technician;
    private String resolution;
    private Instant createdAt;
    private Instant resolvedAt;
    @Version
    private long version;

    public ServiceRequest(AppUser requester) {
        this.requester = requester;
        this.status = RequestStatus.ACIK;
        this.createdAt = Instant.now();
    }

    public void edit(RequestType type, Priority priority, String title, String description, Asset asset) {
        requireStatus(RequestStatus.ACIK, "Yalnızca açık talep düzenlenebilir");
        this.type = type;
        this.priority = priority;
        this.title = title;
        this.description = description;
        this.asset = asset;
    }

    public void take(AppUser technician) {
        requireStatus(RequestStatus.ACIK, "Yalnızca açık talep üstlenilebilir");
        this.technician = technician;
        this.status = RequestStatus.ISLEMDE;
    }

    public void resolve(AppUser by, String resolution) {
        requireStatus(RequestStatus.ISLEMDE, "Yalnızca işlemdeki talep çözülebilir");
        if (!technician.getId().equals(by.getId()) && by.getRole() != Role.ADMIN)
            throw new BusinessException("Talebi yalnızca üstlenen teknisyen veya yönetici çözebilir");
        this.resolution = resolution;
        this.status = RequestStatus.COZULDU;
        this.resolvedAt = Instant.now();
    }

    public void cancel() {
        requireStatus(RequestStatus.ACIK, "Yalnızca açık talep iptal edilebilir");
        this.status = RequestStatus.IPTAL;
    }

    private void requireStatus(RequestStatus expected, String message) {
        if (status != expected) throw new BusinessException(message);
    }
}
