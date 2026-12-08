package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.entity.TokenBlacklist;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.repository.TokenBlacklistRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenBlacklistServiceTest {

    @Mock
    private TokenBlacklistRepository blacklistRepository;
    @Mock
    private AuthTokenRepository authTokenRepository;

    @InjectMocks
    private TokenBlacklistService blacklistService;

    private static AuthToken token(String jti, Instant expiresAt) {
        Account account = new Account();
        account.setId(1L);
        AuthToken token = new AuthToken();
        token.setJti(jti);
        token.setSessionId("sid-1");
        token.setTokenType(TokenType.ACCESS);
        token.setAccount(account);
        token.setExpiresAt(expiresAt);
        return token;
    }

    private static Instant future() {
        return Instant.now().plusSeconds(600);
    }

    @Test
    void blacklist_revokesTokenAndAddsBlacklistRow() {
        AuthToken token = token("jti-1", future());
        when(blacklistRepository.existsByJti("jti-1")).thenReturn(false);

        blacklistService.blacklist(token, RevokeReason.LOGOUT);

        assertThat(token.isRevoked()).isTrue();
        assertThat(token.getRevokedAt()).isNotNull();
        assertThat(token.getRevokeReason()).isEqualTo(RevokeReason.LOGOUT);

        ArgumentCaptor<TokenBlacklist> captor = ArgumentCaptor.forClass(TokenBlacklist.class);
        verify(blacklistRepository).saveAndFlush(captor.capture());
        TokenBlacklist entry = captor.getValue();
        assertThat(entry.getJti()).isEqualTo("jti-1");
        assertThat(entry.getAccountId()).isEqualTo(1L);
        assertThat(entry.getTokenType()).isEqualTo(TokenType.ACCESS);
        assertThat(entry.getReason()).isEqualTo(RevokeReason.LOGOUT);
        assertThat(entry.getExpiresAt()).isEqualTo(token.getExpiresAt());

        // cache dərhal yenilənib: bazaya yenidən getmədən true qaytarır
        assertThat(blacklistService.isBlacklisted("jti-1")).isTrue();
        verify(blacklistRepository, times(1)).existsByJti("jti-1");
    }

    @Test
    void blacklist_isIdempotentWhenAlreadyBlacklisted() {
        AuthToken token = token("jti-1", future());
        when(blacklistRepository.existsByJti("jti-1")).thenReturn(true);

        blacklistService.blacklist(token, RevokeReason.LOGOUT);

        assertThat(token.isRevoked()).isFalse();
        verify(blacklistRepository, never()).saveAndFlush(any());
    }

    @Test
    void blacklist_keepsFirstRevokeReasonWhenTokenAlreadyRevoked() {
        AuthToken token = token("jti-1", future());
        Instant revokedAt = Instant.now().minusSeconds(60);
        token.setRevoked(true);
        token.setRevokedAt(revokedAt);
        token.setRevokeReason(RevokeReason.LOGOUT);
        when(blacklistRepository.existsByJti("jti-1")).thenReturn(false);

        blacklistService.blacklist(token, RevokeReason.LOGOUT_ALL);

        assertThat(token.getRevokeReason()).isEqualTo(RevokeReason.LOGOUT);
        assertThat(token.getRevokedAt()).isEqualTo(revokedAt);
        verify(blacklistRepository).saveAndFlush(any());
    }

    @Test
    void blacklist_doesNotAddExpiredTokenToBlacklist() {
        AuthToken token = token("jti-1", Instant.now().minusSeconds(60));
        when(blacklistRepository.existsByJti("jti-1")).thenReturn(false);

        blacklistService.blacklist(token, RevokeReason.LOGOUT);

        assertThat(token.isRevoked()).isTrue();
        verify(blacklistRepository, never()).saveAndFlush(any());
    }

    @Test
    void blacklist_swallowsDuplicateInsertFromParallelLogout() {
        AuthToken token = token("jti-1", future());
        when(blacklistRepository.existsByJti("jti-1")).thenReturn(false);
        when(blacklistRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("uk_blacklist_jti"));

        assertThatCode(() -> blacklistService.blacklist(token, RevokeReason.LOGOUT)).doesNotThrowAnyException();
        assertThat(blacklistService.isBlacklisted("jti-1")).isTrue();
    }

    @Test
    void revokeSession_blacklistsAllActiveTokensOfSession() {
        AuthToken access = token("jti-a", future());
        AuthToken refresh = token("jti-r", future());
        when(authTokenRepository.findAllBySessionIdAndRevokedFalse("sid-1")).thenReturn(List.of(access, refresh));

        int count = blacklistService.revokeSession("sid-1", RevokeReason.SESSION_REVOKED);

        assertThat(count).isEqualTo(2);
        assertThat(access.getRevokeReason()).isEqualTo(RevokeReason.SESSION_REVOKED);
        assertThat(refresh.getRevokeReason()).isEqualTo(RevokeReason.SESSION_REVOKED);
        verify(blacklistRepository, times(2)).saveAndFlush(any());
    }

    @Test
    void revokeAll_blacklistsAllActiveTokensOfAccount() {
        AuthToken token = token("jti-a", future());
        when(authTokenRepository.findAllByAccountIdAndRevokedFalse(1L)).thenReturn(List.of(token));

        int count = blacklistService.revokeAll(1L, RevokeReason.PASSWORD_CHANGED);

        assertThat(count).isEqualTo(1);
        assertThat(token.getRevokeReason()).isEqualTo(RevokeReason.PASSWORD_CHANGED);
    }

    @Test
    void revokeAll_returnsZeroWhenNoActiveTokens() {
        when(authTokenRepository.findAllByAccountIdAndRevokedFalse(1L)).thenReturn(List.of());

        assertThat(blacklistService.revokeAll(1L, RevokeReason.ADMIN_REVOKE)).isZero();
        verify(blacklistRepository, never()).saveAndFlush(any());
    }

    @Test
    void isBlacklisted_queriesDatabaseOnceAndCachesResult() {
        when(blacklistRepository.existsByJti("jti-1")).thenReturn(false);

        assertThat(blacklistService.isBlacklisted("jti-1")).isFalse();
        assertThat(blacklistService.isBlacklisted("jti-1")).isFalse();

        verify(blacklistRepository, times(1)).existsByJti("jti-1");
    }
}
