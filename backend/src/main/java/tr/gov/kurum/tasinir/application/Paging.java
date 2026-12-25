package tr.gov.kurum.tasinir.application;

import java.util.Set;
import org.springframework.data.domain.*;

/** İstemcinin sayfa boyutu ve sıralama alanı sınırlandırılır. */
final class Paging {
    private Paging() {}

    static Pageable safe(Pageable p, Set<String> sortable, Sort fallback) {
        var orders = p.getSort().stream().filter(o -> sortable.contains(o.getProperty())).toList();
        return PageRequest.of(p.getPageNumber(), Math.min(p.getPageSize(), 100),
                orders.isEmpty() ? fallback : Sort.by(orders));
    }

    /** LIKE özel karakterleri kaçırılmış "içerir" deseni. */
    static String contains(String text) {
        // Veritabanındaki lower() ile aynı sonuç: "I" -> "i", "İ" -> "i" (Java tek başına "İ" harfini iki karaktere çevirir)
        return "%" + text.trim().replace('İ', 'i').toLowerCase(java.util.Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
