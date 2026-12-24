package tr.gov.kurum.tasinir.web;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tr.gov.kurum.tasinir.application.*;
import tr.gov.kurum.tasinir.application.Dtos.*;
import tr.gov.kurum.tasinir.domain.*;
import tr.gov.kurum.tasinir.infrastructure.audit.AuditLogQueries;
import tr.gov.kurum.tasinir.infrastructure.persistence.ReportQueries;
import tr.gov.kurum.tasinir.infrastructure.security.CurrentUser;

@Tag(name = "Sayım, rapor ve denetim")
@RestController
@RequestMapping("/api")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class OversightController {
    private final StockCountService counts;
    private final ReportQueries reports;
    private final AuditLogQueries audit;

    record Summary(List<ReportQueries.AssignmentDistribution> assets, List<ReportQueries.RequestStats> requests) {}

    @GetMapping("/reports/summary")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    Summary summary() { return new Summary(reports.assignmentsByUnit(), reports.requestsByUnit()); }

    @GetMapping("/audit")
    @PreAuthorize("hasRole('ADMIN')")
    PageResult<AuditLogQueries.Entry> audit(@RequestParam(required = false) String entityType,
                                            @RequestParam(required = false) String username,
                                            Pageable pageable) {
        String type = blankToNull(entityType);
        String user = blankToNull(username);
        int size = Math.min(pageable.getPageSize(), 100);
        long total = audit.count(type, user);
        return new PageResult<>(audit.find(type, user, size, (long) pageable.getPageNumber() * size),
                pageable.getPageNumber(), size, total, (int) ((total + size - 1) / size));
    }

    @GetMapping("/counts")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    List<CountDto> list() { return counts.list(); }

    @GetMapping("/counts/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    CountDetail detail(@PathVariable Long id) { return counts.detail(id); }

    @PostMapping("/counts")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    CountDto open(@Valid @RequestBody CountRequest body) { return counts.open(body); }

    @PostMapping("/counts/{id}/scan")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    CountDetail scan(@PathVariable Long id, @Valid @RequestBody ScanRequest body) { return counts.scan(id, body.tag()); }

    @PostMapping("/counts/{id}/close")
    @PreAuthorize("hasRole('ADMIN')")
    CountDetail close(@PathVariable Long id) { return counts.close(id); }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
