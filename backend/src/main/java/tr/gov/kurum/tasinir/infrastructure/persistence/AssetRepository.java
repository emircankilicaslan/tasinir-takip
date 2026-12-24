package tr.gov.kurum.tasinir.infrastructure.persistence;

import tr.gov.kurum.tasinir.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;

public interface AssetRepository extends JpaRepository<Asset, Long>, JpaSpecificationExecutor<Asset> {
    @Override @EntityGraph(attributePaths = "unit")
    Page<Asset> findAll(Specification<Asset> spec, Pageable pageable);

    Optional<Asset> findByIdAndDeletedFalse(Long id);
    Optional<Asset> findByTagIgnoreCaseAndDeletedFalse(String tag);
    boolean existsByTagIgnoreCase(String tag);
    List<Asset> findByUnitIdAndDeletedFalseAndStatusNot(Long unitId, AssetStatus status);
}
