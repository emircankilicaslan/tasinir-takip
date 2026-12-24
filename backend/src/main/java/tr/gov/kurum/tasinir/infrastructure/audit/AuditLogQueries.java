package tr.gov.kurum.tasinir.infrastructure.audit;

import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AuditLogQueries {

    public record Entry(long id, String username, String ipAddress, String action, String entityType,
                        long entityId, String oldValues, String newValues, Instant occurredAt) {}

    private static final String FILTER = """
             FROM audit_logs
            WHERE (CAST(:type AS text) IS NULL OR entity_type = :type)
              AND (CAST(:username AS text) IS NULL OR username = :username)""";

    private final JdbcClient jdbc;

    public AuditLogQueries(JdbcClient jdbc) { this.jdbc = jdbc; }

    public List<Entry> find(String type, String username, int size, long offset) {
        return jdbc.sql("SELECT * " + FILTER + " ORDER BY id DESC LIMIT :size OFFSET :offset")
                .param("type", type).param("username", username).param("size", size).param("offset", offset)
                .query((rs, i) -> new Entry(rs.getLong("id"), rs.getString("username"), rs.getString("ip_address"),
                        rs.getString("action"), rs.getString("entity_type"), rs.getLong("entity_id"),
                        rs.getString("old_values"), rs.getString("new_values"),
                        rs.getTimestamp("occurred_at").toInstant()))
                .list();
    }

    public long count(String type, String username) {
        return jdbc.sql("SELECT COUNT(*) " + FILTER).param("type", type).param("username", username)
                .query(Long.class).single();
    }
}
