package tr.gov.kurum.tasinir.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;
import lombok.Getter;

/** Kamu verisi fiziksel silinmez; kayıt pasife alınır. */
@Getter
@MappedSuperclass
public abstract class SoftDeletable {
    @Column(name = "is_deleted", nullable = false)
    private boolean deleted;
    private Instant deletedAt;

    public void softDelete() {
        this.deleted = true;
        this.deletedAt = Instant.now();
    }
}
