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
import tr.gov.kurum.tasinir.infrastructure.security.CurrentUser;

@Tag(name = "Talepler")
@RestController
@RequestMapping("/api/requests")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class RequestController {
    private final RequestService requests;

    @GetMapping
    PageResult<RequestDto> search(@RequestParam(required = false) String q,
                                  @RequestParam(required = false) RequestStatus status,
                                  @AuthenticationPrincipal CurrentUser user, Pageable pageable) {
        return requests.search(q, status, user, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    RequestDto create(@Valid @RequestBody RequestForm body, @AuthenticationPrincipal CurrentUser user) {
        return requests.create(body, user);
    }

    @PutMapping("/{id}")
    RequestDto update(@PathVariable Long id, @Valid @RequestBody RequestForm body,
                      @AuthenticationPrincipal CurrentUser user) {
        return requests.update(id, body, user);
    }

    @PostMapping("/{id}/take")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    RequestDto take(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) { return requests.take(id, user); }

    @PostMapping("/{id}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    RequestDto resolve(@PathVariable Long id, @Valid @RequestBody ResolveForm body,
                       @AuthenticationPrincipal CurrentUser user) {
        return requests.resolve(id, body, user);
    }

    @PostMapping("/{id}/cancel")
    RequestDto cancel(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return requests.cancel(id, user);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) { requests.delete(id); }
}
