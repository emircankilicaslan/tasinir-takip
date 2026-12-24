package tr.gov.kurum.tasinir.infrastructure.persistence;

import tr.gov.kurum.tasinir.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface UserRepository extends JpaRepository<AppUser, Long>, JpaSpecificationExecutor<AppUser> {
    @EntityGraph(attributePaths = "unit")
    Optional<AppUser> findByUsernameAndDeletedFalse(String username);

    @EntityGraph(attributePaths = "unit")
    List<AppUser> findByDeletedFalseOrderByFullName();

    boolean existsByUsername(String username);
}
