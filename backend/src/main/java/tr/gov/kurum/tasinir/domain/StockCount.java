package tr.gov.kurum.tasinir.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

/** Yıl sonu sayımı: bir birimin kayıtlı demirbaşları yerinde okutulur. */
@Getter
@Entity
@Table(name = "stock_counts")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockCount implements Audited {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Unit unit;
    private boolean closed;
    private Instant startedAt;
    private Instant closedAt;

    public StockCount(String name, Unit unit) {
        this.name = name;
        this.unit = unit;
        this.startedAt = Instant.now();
    }

    public void requireOpen() {
        if (closed) throw new BusinessException("Sayım kapatılmış");
    }

    public void close() {
        requireOpen();
        closed = true;
        closedAt = Instant.now();
    }
}
