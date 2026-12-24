package tr.gov.kurum.tasinir.infrastructure.persistence;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Raporlar elle yazılmış SQL ile (JOIN + GROUP BY) alınır. */
@Repository
public class ReportQueries {

    public record AssignmentDistribution(String unit, long total, long assigned, long inStore) {}
    public record RequestStats(String unit, long open, long resolved) {}

    private final JdbcClient jdbc;

    public ReportQueries(JdbcClient jdbc) { this.jdbc = jdbc; }

    public List<AssignmentDistribution> assignmentsByUnit() {
        return jdbc.sql("""
                SELECT u.name AS unit,
                       COUNT(a.id)                                      AS total,
                       COUNT(a.id) FILTER (WHERE a.status = 'ZIMMETLI') AS assigned,
                       COUNT(a.id) FILTER (WHERE a.status = 'DEPODA')   AS in_store
                  FROM units u
                  LEFT JOIN assets a ON a.unit_id = u.id AND NOT a.is_deleted
                 GROUP BY u.id, u.name
                 ORDER BY u.name""")
            .query(AssignmentDistribution.class).list();
    }

    public List<RequestStats> requestsByUnit() {
        return jdbc.sql("""
                SELECT u.name AS unit,
                       COUNT(r.id) FILTER (WHERE r.status IN ('ACIK','ISLEMDE')) AS open,
                       COUNT(r.id) FILTER (WHERE r.status = 'COZULDU')           AS resolved
                  FROM units u
                  LEFT JOIN users p    ON p.unit_id = u.id
                  LEFT JOIN requests r ON r.requester_id = p.id AND NOT r.is_deleted
                 GROUP BY u.id, u.name
                 ORDER BY u.name""")
            .query(RequestStats.class).list();
    }
}
