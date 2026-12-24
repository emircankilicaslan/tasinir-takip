package tr.gov.kurum.tasinir.domain;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;

@Getter
@Entity
@Table(name = "stock_count_items")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockCountItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "count_id")
    private StockCount count;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Asset asset;
    /** false: birimin kaydında yokken sayımda çıkan (fazla) demirbaş. */
    private boolean expected;
    private Instant foundAt;

    public StockCountItem(StockCount count, Asset asset, boolean expected) {
        this.count = count;
        this.asset = asset;
        this.expected = expected;
    }

    public void markFound() {
        if (foundAt == null) foundAt = Instant.now();
    }
}
