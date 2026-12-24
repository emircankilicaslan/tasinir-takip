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

@Tag(name = "Demirbaş ve zimmet")
@RestController
@RequestMapping("/api")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class AssetController {
    private final AssetService assets;
    private final AssignmentService assignments;

    @GetMapping("/assets")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    PageResult<AssetDto> search(@RequestParam(required = false) String q,
                                @RequestParam(required = false) AssetStatus status,
                                @RequestParam(required = false) Long unitId,
                                Pageable pageable) {
        return assets.search(q, status, unitId, pageable);
    }

    @GetMapping("/assets/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    AssetDetail detail(@PathVariable Long id) { return assets.detail(id); }

    @PostMapping("/assets")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    @ResponseStatus(HttpStatus.CREATED)
    AssetDto create(@Valid @RequestBody AssetRequest body) { return assets.create(body); }

    @PutMapping("/assets/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    AssetDto update(@PathVariable Long id, @Valid @RequestBody AssetRequest body) { return assets.update(id, body); }

    @PostMapping("/assets/{id}/scrap")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void scrap(@PathVariable Long id) { assets.scrap(id); }

    @DeleteMapping("/assets/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id) { assets.delete(id); }

    @PostMapping("/assets/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    @ResponseStatus(HttpStatus.CREATED)
    AssignmentDto assign(@PathVariable Long id, @Valid @RequestBody AssignRequest body,
                         @AuthenticationPrincipal CurrentUser user) {
        return assignments.assign(id, body, user);
    }

    @GetMapping("/assignments/mine")
    List<AssignmentDto> mine(@AuthenticationPrincipal CurrentUser user) { return assignments.mine(user); }

    @GetMapping("/assignments/{id}")
    AssignmentDto receipt(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return assignments.receipt(id, user);
    }

    @PostMapping("/assignments/{id}/accept")
    AssignmentDto accept(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return assignments.respond(id, true, user);
    }

    @PostMapping("/assignments/{id}/reject")
    AssignmentDto reject(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
        return assignments.respond(id, false, user);
    }

    @PostMapping("/assignments/{id}/return")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    AssignmentDto giveBack(@PathVariable Long id) { return assignments.giveBack(id); }
}
