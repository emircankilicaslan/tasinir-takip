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

@Tag(name = "Kimlik, kullanıcı ve birim")
@RestController
@RequestMapping("/api")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class AccountController {
    private final UserService users;

    @PostMapping("/auth/login")
    LoginResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        return users.login(body, request.getRemoteAddr());
    }

    @GetMapping("/auth/me")
    UserDto me(@AuthenticationPrincipal CurrentUser user) { return users.me(user); }

    @GetMapping("/units")
    List<UnitDto> units() { return users.unitList(); }

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('ADMIN','TEKNISYEN')")
    List<UserDto> list() { return users.list(); }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    UserDto create(@Valid @RequestBody UserRequest body) { return users.create(body); }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deactivate(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) { users.deactivate(id, user); }
}
