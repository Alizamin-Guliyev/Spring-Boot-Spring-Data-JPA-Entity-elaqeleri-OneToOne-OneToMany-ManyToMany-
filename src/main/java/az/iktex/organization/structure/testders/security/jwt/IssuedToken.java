package az.iktex.organization.structure.testders.security.jwt;

import az.iktex.organization.structure.testders.enums.TokenType;

import java.time.Instant;

// jti və expiresAt bazaya (auth_tokens) yazmaq üçün lazımdır
public record IssuedToken(String value, String jti, TokenType type,
                          Instant issuedAt, Instant expiresAt) {
}
