package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.entity.TokenBlacklist;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.ForbiddenException;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.exception.UnauthorizedException;
import az.iktex.organization.structure.testders.mapper.AccountMapper;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.repository.TokenBlacklistRepository;
import az.iktex.organization.structure.testders.request.ChangePasswordRequest;
import az.iktex.organization.structure.testders.request.LoginRequest;
import az.iktex.organization.structure.testders.request.RefreshRequest;
import az.iktex.organization.structure.testders.request.RegisterRequest;
import az.iktex.organization.structure.testders.response.AccountResponse;
import az.iktex.organization.structure.testders.response.AuthResponse;
import az.iktex.organization.structure.testders.response.SessionResponse;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import az.iktex.organization.structure.testders.security.jwt.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private AuthTokenRepository authTokenRepository;
    @Mock
    private TokenBlacklistRepository blacklistRepository;
    @Mock
    private AccountMapper accountMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;
    @Mock
    private TokenService tokenService;
    @Mock
    private TokenBlacklistService blacklistService;

    @InjectMocks
    private AuthService authService;

    private final AccountResponse accountResponse = mock(AccountResponse.class);
    private final AuthResponse authResponse = new AuthResponse("Bearer", "access", 900, "refresh", 604800);
    private final AuthPrincipal principal = new AuthPrincipal(1L, "ali", Role.USER, "jti-a", "sid-1");

    private static Account account(String username, boolean enabled) {
        Account account = new Account();
        account.setId(1L);
        account.setUsername(username);
        account.setPassword("hash");
        account.setRole(Role.USER);
        account.setEnabled(enabled);
        return account;
    }

    @Nested
    class Register {

        private final RegisterRequest request = new RegisterRequest("ali", "ali@mail.az", "Test1234");

        @Test
        void savesAccountWithUserRoleAndHashedPassword() {
            when(accountRepository.existsByUsername("ali")).thenReturn(false);
            when(accountRepository.existsByEmail("ali@mail.az")).thenReturn(false);
            when(passwordEncoder.encode("Test1234")).thenReturn("hash");
            when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(accountMapper.toResponse(any(Account.class))).thenReturn(accountResponse);

            assertThat(authService.register(request)).isSameAs(accountResponse);

            ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
            verify(accountRepository).save(captor.capture());
            Account saved = captor.getValue();
            assertThat(saved.getUsername()).isEqualTo("ali");
            assertThat(saved.getEmail()).isEqualTo("ali@mail.az");
            assertThat(saved.getPassword()).isEqualTo("hash");
            assertThat(saved.getRole()).isEqualTo(Role.USER);
        }

        @Test
        void throwsWhenUsernameExists() {
            when(accountRepository.existsByUsername("ali")).thenReturn(true);

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(AlreadyExistsException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.ACCOUNT_USERNAME_EXISTS);
            verify(accountRepository, never()).save(any());
        }

        @Test
        void throwsWhenEmailExists() {
            when(accountRepository.existsByUsername("ali")).thenReturn(false);
            when(accountRepository.existsByEmail("ali@mail.az")).thenReturn(true);

            assertThatThrownBy(() -> authService.register(request))
                    .isInstanceOf(AlreadyExistsException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.ACCOUNT_EMAIL_EXISTS);
            verify(accountRepository, never()).save(any());
        }
    }

    @Nested
    class Login {

        private final LoginRequest request = new LoginRequest("ali", "Test1234");

        @Test
        void issuesTokensAndResetsFailedAttempts() {
            Account account = account("ali", true);
            account.setFailedLoginAttempts(3);
            account.setLockedUntil(Instant.now().minusSeconds(60));
            Authentication authentication = mock(Authentication.class);
            when(authentication.getName()).thenReturn("ali");
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
            when(accountRepository.findByUsername("ali")).thenReturn(Optional.of(account));
            when(tokenService.issuePair(any(Account.class), anyString())).thenReturn(authResponse);

            assertThat(authService.login(request)).isSameAs(authResponse);
            assertThat(account.getFailedLoginAttempts()).isZero();
            assertThat(account.getLockedUntil()).isNull();
            verify(tokenService).issuePair(any(Account.class), anyString());
        }

        @Test
        void throwsBadCredentialsWhenAccountDisappearsAfterAuthentication() {
            Authentication authentication = mock(Authentication.class);
            when(authentication.getName()).thenReturn("ali");
            when(authenticationManager.authenticate(any())).thenReturn(authentication);
            when(accountRepository.findByUsername("ali")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.login(request)).isInstanceOf(BadCredentialsException.class);
            verify(tokenService, never()).issuePair(any(), any());
        }

        @Test
        void wrongPassword_incrementsFailedAttempts() {
            Account account = account("ali", true);
            account.setFailedLoginAttempts(2);
            BadCredentialsException bad = new BadCredentialsException("Bad credentials");
            when(authenticationManager.authenticate(any())).thenThrow(bad);
            when(accountRepository.findByUsernameOrEmail("ali", "ali")).thenReturn(Optional.of(account));

            assertThatThrownBy(() -> authService.login(request)).isSameAs(bad);
            assertThat(account.getFailedLoginAttempts()).isEqualTo(3);
            assertThat(account.getLockedUntil()).isNull();
        }

        @Test
        void fifthWrongPassword_locksAccountFor15Minutes() {
            Account account = account("ali", true);
            account.setFailedLoginAttempts(4);
            when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));
            when(accountRepository.findByUsernameOrEmail("ali", "ali")).thenReturn(Optional.of(account));

            assertThatThrownBy(() -> authService.login(request)).isInstanceOf(BadCredentialsException.class);
            assertThat(account.getFailedLoginAttempts()).isZero();
            assertThat(account.getLockedUntil())
                    .isAfter(Instant.now().plusSeconds(14 * 60))
                    .isBefore(Instant.now().plusSeconds(16 * 60));
        }

        @Test
        void unknownUser_throwsSameBadCredentials() {
            BadCredentialsException bad = new BadCredentialsException("Bad credentials");
            when(authenticationManager.authenticate(any())).thenThrow(bad);
            when(accountRepository.findByUsernameOrEmail("ali", "ali")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.login(request)).isSameAs(bad);
        }

        @Test
        void disabledAccount_propagatesDisabledException() {
            DisabledException disabled = new DisabledException("disabled");
            when(authenticationManager.authenticate(any())).thenThrow(disabled);

            assertThatThrownBy(() -> authService.login(request)).isSameAs(disabled);
            verify(accountRepository, never()).findByUsernameOrEmail(any(), any());
        }
    }

    @Nested
    class Refresh {

        private final RefreshRequest request = new RefreshRequest("refresh-token");

        private Claims refreshClaims() {
            Claims claims = mock(Claims.class);
            when(claims.get("type", String.class)).thenReturn(TokenType.REFRESH.name());
            when(claims.getId()).thenReturn("jti-r");
            return claims;
        }

        private TokenBlacklist blacklisted(RevokeReason reason) {
            TokenBlacklist entry = new TokenBlacklist();
            entry.setJti("jti-r");
            entry.setAccountId(1L);
            entry.setReason(reason);
            return entry;
        }

        @Test
        void rotatesTokensInSameSession() {
            Claims claims = refreshClaims();
            when(claims.getSubject()).thenReturn("ali");
            when(claims.get("sid", String.class)).thenReturn("sid-1");
            Account account = account("ali", true);
            when(jwtService.parse("refresh-token")).thenReturn(claims);
            when(blacklistRepository.findByJti("jti-r")).thenReturn(Optional.empty());
            when(accountRepository.findByUsername("ali")).thenReturn(Optional.of(account));
            when(tokenService.issuePair(account, "sid-1")).thenReturn(authResponse);

            assertThat(authService.refresh(request)).isSameAs(authResponse);
            verify(blacklistService).revokeSession("sid-1", RevokeReason.REFRESH_ROTATION);
        }

        @Test
        void throwsExpiredWhenTokenExpired() {
            when(jwtService.parse("refresh-token")).thenThrow(new ExpiredJwtException(null, null, "expired"));

            assertThatThrownBy(() -> authService.refresh(request))
                    .isInstanceOf(UnauthorizedException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.AUTH_TOKEN_EXPIRED);
        }

        @Test
        void throwsInvalidWhenSignatureOrFormatWrong() {
            when(jwtService.parse("refresh-token")).thenThrow(new MalformedJwtException("bad"));

            assertThatThrownBy(() -> authService.refresh(request))
                    .isInstanceOf(UnauthorizedException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.AUTH_TOKEN_INVALID);
        }

        @Test
        void throwsInvalidWhenTokenEmpty() {
            when(jwtService.parse("refresh-token")).thenThrow(new IllegalArgumentException("empty"));

            assertThatThrownBy(() -> authService.refresh(request))
                    .isInstanceOf(UnauthorizedException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.AUTH_TOKEN_INVALID);
        }

        @Test
        void throwsTypeMismatchWhenAccessTokenSent() {
            Claims claims = mock(Claims.class);
            when(claims.get("type", String.class)).thenReturn(TokenType.ACCESS.name());
            when(jwtService.parse("refresh-token")).thenReturn(claims);

            assertThatThrownBy(() -> authService.refresh(request))
                    .isInstanceOf(UnauthorizedException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.AUTH_TOKEN_TYPE_MISMATCH);
            verify(tokenService, never()).issuePair(any(), any());
        }

        @Test
        void reuseOfRotatedToken_revokesAllTokensAndThrowsReused() {
            Claims claims = refreshClaims();
            when(claims.get("sid", String.class)).thenReturn("sid-1");
            when(jwtService.parse("refresh-token")).thenReturn(claims);
            when(blacklistRepository.findByJti("jti-r")).thenReturn(Optional.of(blacklisted(RevokeReason.REFRESH_ROTATION)));

            assertThatThrownBy(() -> authService.refresh(request))
                    .isInstanceOf(UnauthorizedException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.AUTH_REFRESH_REUSED);
            verify(blacklistService).revokeAll(1L, RevokeReason.REFRESH_REUSE_DETECTED);
            verify(tokenService, never()).issuePair(any(), any());
        }

        @Test
        void tokenRevokedForOtherReason_throwsRevoked() {
            Claims claims = refreshClaims();
            when(jwtService.parse("refresh-token")).thenReturn(claims);
            when(blacklistRepository.findByJti("jti-r")).thenReturn(Optional.of(blacklisted(RevokeReason.LOGOUT)));

            assertThatThrownBy(() -> authService.refresh(request))
                    .isInstanceOf(UnauthorizedException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.AUTH_TOKEN_REVOKED);
            verify(blacklistService, never()).revokeAll(anyLong(), any());
        }

        @Test
        void throwsDisabledWhenAccountDisabled() {
            Claims claims = refreshClaims();
            when(claims.getSubject()).thenReturn("ali");
            when(jwtService.parse("refresh-token")).thenReturn(claims);
            when(blacklistRepository.findByJti("jti-r")).thenReturn(Optional.empty());
            when(accountRepository.findByUsername("ali")).thenReturn(Optional.of(account("ali", false)));

            assertThatThrownBy(() -> authService.refresh(request))
                    .isInstanceOf(ForbiddenException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.AUTH_ACCOUNT_DISABLED);
            verify(blacklistService, never()).revokeSession(any(), any());
        }

        @Test
        void throwsDisabledWhenAccountDeleted() {
            Claims claims = refreshClaims();
            when(claims.getSubject()).thenReturn("ali");
            when(jwtService.parse("refresh-token")).thenReturn(claims);
            when(blacklistRepository.findByJti("jti-r")).thenReturn(Optional.empty());
            when(accountRepository.findByUsername("ali")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.refresh(request))
                    .isInstanceOf(ForbiddenException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.AUTH_ACCOUNT_DISABLED);
        }
    }

    @Nested
    class Sessions {

        private AuthToken refreshToken(String sessionId, Long accountId) {
            Account account = new Account();
            account.setId(accountId);
            AuthToken token = new AuthToken();
            token.setSessionId(sessionId);
            token.setAccount(account);
            token.setIssuedAt(Instant.parse("2026-12-08T10:00:00Z"));
            token.setExpiresAt(Instant.parse("2026-12-15T10:00:00Z"));
            return token;
        }

        @Test
        void logout_revokesCurrentSession() {
            authService.logout(principal);

            verify(blacklistService).revokeSession("sid-1", RevokeReason.LOGOUT);
        }

        @Test
        void logoutAll_revokesAllSessionsOfAccount() {
            authService.logoutAll(principal);

            verify(blacklistService).revokeAll(1L, RevokeReason.LOGOUT_ALL);
        }

        @Test
        void me_returnsCurrentAccount() {
            Account account = account("ali", true);
            when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
            when(accountMapper.toResponse(account)).thenReturn(accountResponse);

            assertThat(authService.me(principal)).isSameAs(accountResponse);
        }

        @Test
        void me_throwsWhenAccountNotFound() {
            when(accountRepository.findById(1L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.me(principal))
                    .isInstanceOf(NotFoundException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        }

        @Test
        void sessions_marksCurrentSession() {
            when(authTokenRepository.findActive(any(), any(), any()))
                    .thenReturn(List.of(refreshToken("sid-2", 1L), refreshToken("sid-1", 1L)));

            List<SessionResponse> sessions = authService.sessions(principal);

            assertThat(sessions).containsExactly(
                    new SessionResponse("sid-2", Instant.parse("2026-12-08T10:00:00Z"), Instant.parse("2026-12-15T10:00:00Z"), false),
                    new SessionResponse("sid-1", Instant.parse("2026-12-08T10:00:00Z"), Instant.parse("2026-12-15T10:00:00Z"), true));
            verify(authTokenRepository).findActive(org.mockito.ArgumentMatchers.eq(1L),
                    org.mockito.ArgumentMatchers.eq(TokenType.REFRESH), any(Instant.class));
        }

        @Test
        void revokeSession_revokesOwnSession() {
            when(authTokenRepository.findAllBySessionIdAndRevokedFalse("sid-2"))
                    .thenReturn(List.of(refreshToken("sid-2", 1L), refreshToken("sid-2", 1L)));

            authService.revokeSession(principal, "sid-2");

            verify(blacklistService).revokeSession("sid-2", RevokeReason.SESSION_REVOKED);
        }

        @Test
        void revokeSession_throwsWhenSessionNotFound() {
            when(authTokenRepository.findAllBySessionIdAndRevokedFalse("sid-x")).thenReturn(List.of());

            assertThatThrownBy(() -> authService.revokeSession(principal, "sid-x"))
                    .isInstanceOf(NotFoundException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_FOUND);
            verify(blacklistService, never()).revokeSession(any(), any());
        }

        @Test
        void revokeSession_throwsWhenSessionBelongsToAnotherAccount() {
            when(authTokenRepository.findAllBySessionIdAndRevokedFalse("sid-9"))
                    .thenReturn(List.of(refreshToken("sid-9", 2L)));

            assertThatThrownBy(() -> authService.revokeSession(principal, "sid-9"))
                    .isInstanceOf(NotFoundException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.SESSION_NOT_FOUND);
            verify(blacklistService, never()).revokeSession(any(), any());
        }
    }

    @Nested
    class ChangePassword {

        @Test
        void changesPasswordAndRevokesAllTokens() {
            Account account = account("ali", true);
            when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
            when(passwordEncoder.matches("Old12345", "hash")).thenReturn(true);
            when(passwordEncoder.matches("New12345", "hash")).thenReturn(false);
            when(passwordEncoder.encode("New12345")).thenReturn("new-hash");

            authService.changePassword(principal, new ChangePasswordRequest("Old12345", "New12345"));

            assertThat(account.getPassword()).isEqualTo("new-hash");
            assertThat(account.getPasswordChangedAt()).isNotNull();
            verify(blacklistService).revokeAll(1L, RevokeReason.PASSWORD_CHANGED);
        }

        @Test
        void throwsWhenOldPasswordWrong() {
            Account account = account("ali", true);
            when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
            when(passwordEncoder.matches("Wrong123", "hash")).thenReturn(false);

            assertThatThrownBy(() -> authService.changePassword(principal, new ChangePasswordRequest("Wrong123", "New12345")))
                    .isInstanceOf(InvalidRequestException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.AUTH_OLD_PASSWORD_WRONG);
            assertThat(account.getPassword()).isEqualTo("hash");
            verify(blacklistService, never()).revokeAll(anyLong(), any());
        }

        @Test
        void throwsWhenNewPasswordSameAsOld() {
            when(accountRepository.findById(1L)).thenReturn(Optional.of(account("ali", true)));
            when(passwordEncoder.matches("Old12345", "hash")).thenReturn(true);

            assertThatThrownBy(() -> authService.changePassword(principal, new ChangePasswordRequest("Old12345", "Old12345")))
                    .isInstanceOf(InvalidRequestException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.AUTH_PASSWORD_SAME);
            verify(passwordEncoder, never()).encode(any());
        }
    }
}
