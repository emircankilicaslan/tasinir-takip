package tr.gov.kurum.tasinir.infrastructure.persistence;

import tr.gov.kurum.tasinir.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;

public interface RequestRepository extends JpaRepository<ServiceRequest, Long>, JpaSpecificationExecutor<ServiceRequest> {
    @Override @EntityGraph(attributePaths = {"requester", "technician", "asset"})
    Page<ServiceRequest> findAll(Specification<ServiceRequest> spec, Pageable pageable);

    Optional<ServiceRequest> findByIdAndDeletedFalse(Long id);

    /** Aynı cihazda tekrarlayan arıza, onarım yerine yenileme değerlendirmesi için gösterilir. */
    long countByAssetIdAndTypeAndDeletedFalseAndStatusNot(Long assetId, RequestType type, RequestStatus status);
}
