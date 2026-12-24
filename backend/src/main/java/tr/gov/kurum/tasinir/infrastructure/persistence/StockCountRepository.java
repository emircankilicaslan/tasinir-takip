package tr.gov.kurum.tasinir.infrastructure.persistence;

import tr.gov.kurum.tasinir.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface StockCountRepository extends JpaRepository<StockCount, Long>, JpaSpecificationExecutor<StockCount> {
    @EntityGraph(attributePaths = "unit")
    List<StockCount> findAllByOrderByStartedAtDesc();
    boolean existsByUnitIdAndClosedFalse(Long unitId);
}
