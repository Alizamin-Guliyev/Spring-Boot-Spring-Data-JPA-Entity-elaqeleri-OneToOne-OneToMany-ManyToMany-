package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.response.AuthResponse;
import az.iktex.organization.structure.testders.security.jwt.IssuedToken;
import az.iktex.organization.structure.testders.security.jwt.JwtProperties;
import az.iktex.organization.structure.testders.security.jwt.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    @Mock
    private JwtService jwtService;
    @Mock
    private AuthTokenRepository authTokenRepository;

    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties("secret", "school-api", Duration.ofMinutes(15), Duration.ofDays(7));
        tokenService = new TokenService(jwtService, properties, authTokenRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    void issuePair_generatesBothTokensAndSavesOnlyJti() {
        Account account = new Account();
        Instant now = Instant.now();
        IssuedToken access = new IssuedToken("access-value", "jti-a", TokenType.ACCESS, now, now.plusSeconds(900));
        IssuedToken refresh = new IssuedToken("refresh-value", "jti-r", TokenType.REFRESH, now, now.plusSeconds(604800));
        when(jwtService.generate(account, TokenType.ACCESS, "sid-1")).thenReturn(access);
        when(jwtService.generate(account, TokenType.REFRESH, "sid-1")).thenReturn(refresh);

        AuthResponse response = tokenService.issuePair(account, "sid-1");

        assertThat(response).isEqualTo(new AuthResponse("Bearer", "access-value", 900, "refresh-value", 604800));

        ArgumentCaptor<List<AuthToken>> captor = ArgumentCaptor.forClass(List.class);
        verify(authTokenRepository).saveAll(captor.capture());
        List<AuthToken> saved = captor.getValue();
        assertThat(saved).hasSize(2);
        assertThat(saved).extracting(AuthToken::getJti).containsExactly("jti-a", "jti-r");
        assertThat(saved).extracting(AuthToken::getTokenType).containsExactly(TokenType.ACCESS, TokenType.REFRESH);
        assertThat(saved).allSatisfy(token -> {
            assertThat(token.getSessionId()).isEqualTo("sid-1");
            assertThat(token.getAccount()).isSameAs(account);
            assertThat(token.getIssuedAt()).isEqualTo(now);
            assertThat(token.isRevoked()).isFalse();
        });
        assertThat(saved.get(0).getExpiresAt()).isEqualTo(access.expiresAt());
        assertThat(saved.get(1).getExpiresAt()).isEqualTo(refresh.expiresAt());
    }
}
