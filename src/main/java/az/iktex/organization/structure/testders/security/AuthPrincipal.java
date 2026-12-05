package az.iktex.organization.structure.testders.security;

import az.iktex.organization.structure.testders.enums.Role;

// Filter SecurityContext-ə bunu yazır; controller-də @AuthenticationPrincipal ilə alınır
public record AuthPrincipal(Long accountId, String username, Role role, String jti, String sid) {
}
