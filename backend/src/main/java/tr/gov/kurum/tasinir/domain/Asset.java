package tr.gov.kurum.tasinir.domain;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;

@Getter
@Entity
@Table(name = "assets")
@NoArgsConstructor
public class Asset extends SoftDeletable implements Audited {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Setter private String tag;
    @Setter private String name;
    @Setter private String category;
    @Setter private String serialNo;
    @Setter @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Unit unit;
    @Enumerated(EnumType.STRING)
    private AssetStatus status = AssetStatus.DEPODA;
    @Setter private LocalDate acquiredOn;
    @Setter private LocalDate warrantyUntil;
    @Version
    private long version;

    public void reserve() {
        require(status == AssetStatus.DEPODA, "Yalnızca depodaki demirbaş zimmetlenebilir");
        status = AssetStatus.ONAY_BEKLIYOR;
    }

    public void handOver() { status = AssetStatus.ZIMMETLI; }

    public void backToStore() { status = AssetStatus.DEPODA; }

    public void scrap() {
        require(status == AssetStatus.DEPODA, "Zimmetli demirbaş hurdaya ayrılamaz, önce iade alın");
        status = AssetStatus.HURDA;
    }

    @Override
    public void softDelete() {
        require(status == AssetStatus.DEPODA || status == AssetStatus.HURDA, "Zimmetteki demirbaş silinemez");
        super.softDelete();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new BusinessException(message);
    }
}
