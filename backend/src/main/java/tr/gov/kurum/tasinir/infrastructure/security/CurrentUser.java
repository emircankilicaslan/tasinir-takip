package tr.gov.kurum.tasinir.infrastructure.security;

import tr.gov.kurum.tasinir.domain.Role;

/** Kimliği doğrulanmış kullanıcı. Rol her istekte veritabanından okunur. */
public record CurrentUser(Long id, String username, String fullName, Role role) {
    public boolean isStaff() { return role != Role.PERSONEL; }
}
