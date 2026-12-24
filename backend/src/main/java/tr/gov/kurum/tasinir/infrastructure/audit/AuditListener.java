package tr.gov.kurum.tasinir.infrastructure.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManagerFactory;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.*;
import org.hibernate.persister.entity.EntityPersister;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tr.gov.kurum.tasinir.domain.Audited;
import tr.gov.kurum.tasinir.infrastructure.security.CurrentUser;

/**
 * Denetim izi servis kodundan bağımsızdır: {@link Audited} varlıklardaki her ekleme ve değişiklik
 * Hibernate olayında yakalanır ve aynı veritabanı işlemi içinde yazılır. İşlem geri alınırsa kayıt da geri alınır.
 */
@Component
public class AuditListener implements PostInsertEventListener, PostUpdateEventListener, PostDeleteEventListener {

    private final transient EntityManagerFactory factory;
    private final transient JdbcTemplate jdbc;
    private final transient ObjectMapper json;

    public AuditListener(EntityManagerFactory factory, JdbcTemplate jdbc, ObjectMapper json) {
        this.factory = factory;
        this.jdbc = jdbc;
        this.json = json;
    }

    @PostConstruct
    void register() {
        var registry = factory.unwrap(SessionFactoryImplementor.class).getServiceRegistry()
                .getService(EventListenerRegistry.class);
        registry.appendListeners(EventType.POST_INSERT, this);
        registry.appendListeners(EventType.POST_UPDATE, this);
        registry.appendListeners(EventType.POST_DELETE, this);
    }

    @Override
    public void onPostInsert(PostInsertEvent e) {
        if (e.getEntity() instanceof Audited entity) {
            var names = e.getPersister().getPropertyNames();
            var values = new LinkedHashMap<String, Object>();
            for (int i = 0; i < names.length; i++) put(values, names[i], e.getState()[i]);
            write("CREATE", entity, null, values);
        }
    }

    @Override
    public void onPostUpdate(PostUpdateEvent e) {
        if (!(e.getEntity() instanceof Audited entity) || e.getDirtyProperties() == null) return;
        var names = e.getPersister().getPropertyNames();
        var before = new LinkedHashMap<String, Object>();
        var after = new LinkedHashMap<String, Object>();
        boolean softDelete = false;
        for (int i : e.getDirtyProperties()) {
            put(before, names[i], e.getOldState() == null ? null : e.getOldState()[i]);
            put(after, names[i], e.getState()[i]);
            softDelete |= names[i].equals("deleted") && Boolean.TRUE.equals(e.getState()[i]);
        }
        write(softDelete ? "DELETE" : "UPDATE", entity, before, after);
    }

    /** Uygulama fiziksel silme yapmaz; yine de olursa iz bırakır. */
    @Override
    public void onPostDelete(PostDeleteEvent e) {
        if (e.getEntity() instanceof Audited entity) write("DELETE", entity, null, null);
    }

    @Override
    public boolean requiresPostCommitHandling(EntityPersister persister) { return false; }

    private void put(Map<String, Object> target, String name, Object value) {
        if (name.equals("passwordHash") || name.equals("version")) return;
        if (value == null || value instanceof Number || value instanceof Boolean) {
            target.put(name, value);
        } else if (value instanceof Audited ref) {
            target.put(name + "Id", ref.getId());
        } else if (value instanceof tr.gov.kurum.tasinir.domain.Unit unit) {
            target.put(name + "Id", unit.getId());
        } else {
            target.put(name, value.toString());
        }
    }

    private void write(String action, Audited entity, Map<String, Object> before, Map<String, Object> after) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        CurrentUser user = auth != null && auth.getPrincipal() instanceof CurrentUser u ? u : null;
        HttpServletRequest request = RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes s
                ? s.getRequest() : null;
        jdbc.update("""
                INSERT INTO audit_logs (user_id, username, ip_address, action, entity_type, entity_id, old_values, new_values)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)""",
                user == null ? null : user.id(),
                user == null ? "sistem" : user.username(),
                request == null ? null : request.getRemoteAddr(),
                action, entity.getClass().getSimpleName(), entity.getId(), toJson(before), toJson(after));
    }

    private String toJson(Map<String, Object> values) {
        if (values == null) return null;
        try {
            return json.writeValueAsString(values);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
