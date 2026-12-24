package tr.gov.kurum.tasinir.infrastructure.persistence;

import tr.gov.kurum.tasinir.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface StockCountItemRepository extends JpaRepository<StockCountItem, Long>, JpaSpecificationExecutor<StockCountItem> {
    @EntityGraph(attributePaths = {"asset"})
    List<StockCountItem> findByCountIdOrderByAssetTag(Long countId);
    Optional<StockCountItem> findByCountIdAndAssetId(Long countId, Long assetId);
}
