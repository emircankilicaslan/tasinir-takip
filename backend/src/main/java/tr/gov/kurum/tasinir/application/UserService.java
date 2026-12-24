package tr.gov.kurum.tasinir.application;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tr.gov.kurum.tasinir.application.Dtos.*;
import tr.gov.kurum.tasinir.domain.*;
import tr.gov.kurum.tasinir.infrastructure.persistence.*;
import tr.gov.kurum.tasinir.infrastructure.security.*;

@Service
@Transactional
@RequiredArgsConstructor
public class UserService {
    private final UserRepository users;
    private final UnitRepository units;
    private final AssignmentRepository assignments;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final LoginThrottle throttle;

    public static class BadLoginException extends RuntimeException {
        public final boolean throttled;
        BadLoginException(boolean throttled) { this.throttled = throttled; }
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest r, String ip) {
        String key = ip + "|" + r.username();
        if (throttle.blocked(key)) throw new BadLoginException(true);
        AppUser user = users.findByUsernameAndDeletedFalse(r.username())
                .filter(u -> encoder.matches(r.password(), u.getPasswordHash()))
                .orElse(null);
        if (user == null) {
            throttle.failed(key);
            throw new BadLoginException(false);
        }
        throttle.succeeded(key);
        return new LoginResponse(jwt.issue(user.getUsername()), UserDto.of(user));
    }

    @Transactional(readOnly = true)
    public UserDto me(CurrentUser current) {
        return UserDto.of(users.findByUsernameAndDeletedFalse(current.username()).orElseThrow());
    }

    @Transactional(readOnly = true)
    public List<UserDto> list() { return users.findByDeletedFalseOrderByFullName().stream().map(UserDto::of).toList(); }

    @Transactional(readOnly = true)
    public List<UnitDto> unitList() { return units.findAll(Sort.by("name")).stream().map(UnitDto::of).toList(); }

    public UserDto create(UserRequest r) {
        if (users.existsByUsername(r.username())) throw new BusinessException("Bu kullanıcı adı kullanılmış");
        Unit unit = units.findById(r.unitId()).orElseThrow(() -> new NotFoundException("Birim"));
        return UserDto.of(users.save(new AppUser(r.username(), encoder.encode(r.password()), r.fullName().trim(), r.role(), unit)));
    }

    public void deactivate(Long id, CurrentUser by) {
        if (by.id().equals(id)) throw new BusinessException("Kendi hesabınızı pasife alamazsınız");
        AppUser user = users.findById(id).filter(u -> !u.isDeleted()).orElseThrow(() -> new NotFoundException("Kullanıcı"));
        if (assignments.existsByUserIdAndStatusIn(id, List.of(AssignmentStatus.BEKLIYOR, AssignmentStatus.ONAYLANDI)))
            throw new BusinessException("Üzerinde zimmet bulunan personel pasife alınamaz");
        user.softDelete();
    }
}
