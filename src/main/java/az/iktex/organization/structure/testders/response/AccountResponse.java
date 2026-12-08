package az.iktex.organization.structure.testders.response;

import az.iktex.organization.structure.testders.enums.Role;

import java.time.Instant;

// Şifrə (hətta hash) cavabda yoxdur
public record AccountResponse(
        Long id,
        String username,
        String email,
        Role role,
        boolean enabled,
        Instant createdAt
) {
}
