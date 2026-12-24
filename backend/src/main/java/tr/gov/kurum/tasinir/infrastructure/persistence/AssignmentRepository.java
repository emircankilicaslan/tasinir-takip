package tr.gov.kurum.tasinir.infrastructure.persistence;

import tr.gov.kurum.tasinir.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface AssignmentRepository extends JpaRepository<Assignment, Long>, JpaSpecificationExecutor<Assignment> {
    @EntityGraph(attributePaths = {"asset", "user", "user.unit", "assignedBy"})
    List<Assignment> findByUserIdOrderByAssignedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"asset", "user", "user.unit", "assignedBy"})
    List<Assignment> findByAssetIdOrderByAssignedAtDesc(Long assetId);

    boolean existsByUserIdAndStatusIn(Long userId, Collection<AssignmentStatus> statuses);
    boolean existsByAssetIdAndUserIdAndStatus(Long assetId, Long userId, AssignmentStatus status);
}
