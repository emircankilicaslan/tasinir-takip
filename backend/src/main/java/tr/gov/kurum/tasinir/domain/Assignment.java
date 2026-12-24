package tr.gov.kurum.tasinir.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

/** Zimmet: teknisyen oluşturur, personel teslim alır veya reddeder, sonra iade edilir. */
@Getter
@Entity
@Table(name = "assignments")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Assignment implements Audited {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Asset asset;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private AppUser user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "assigned_by")
    private AppUser assignedBy;
    @Enumerated(EnumType.STRING)
    private AssignmentStatus status;
    private Instant assignedAt;
    private Instant respondedAt;
    private Instant returnedAt;
    private String note;
    @Version
    private long version;

    public Assignment(Asset asset, AppUser user, AppUser assignedBy, String note) {
        asset.reserve();
        this.asset = asset;
        this.user = user;
        this.assignedBy = assignedBy;
        this.note = note;
        this.status = AssignmentStatus.BEKLIYOR;
        this.assignedAt = Instant.now();
    }

    public void accept() {
        requirePending();
        status = AssignmentStatus.ONAYLANDI;
        respondedAt = Instant.now();
        asset.handOver();
        asset.setUnit(user.getUnit());
    }

    public void reject() {
        requirePending();
        status = AssignmentStatus.REDDEDILDI;
        respondedAt = Instant.now();
        asset.backToStore();
    }

    public void giveBack() {
        if (status != AssignmentStatus.ONAYLANDI) throw new BusinessException("Yalnızca teslim alınmış zimmet iade edilir");
        status = AssignmentStatus.IADE_EDILDI;
        returnedAt = Instant.now();
        asset.backToStore();
    }

    private void requirePending() {
        if (status != AssignmentStatus.BEKLIYOR) throw new BusinessException("Bu zimmet zaten yanıtlanmış");
    }
}
