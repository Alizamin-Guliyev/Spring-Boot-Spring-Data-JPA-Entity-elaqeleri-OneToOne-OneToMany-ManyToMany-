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
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    // Bonus: ardıcıl 5 uğursuz login -> 15 dəqiqəlik bloklama
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final AccountRepository accountRepository;
    private final AuthTokenRepository authTokenRepository;
    private final TokenBlacklistRepository blacklistRepository;
    private final AccountMapper accountMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TokenService tokenService;
    private final TokenBlacklistService blacklistService;

    @Transactional(propagation = Propagation.REQUIRED)
    public AccountResponse register(RegisterRequest request) {
        if (accountRepository.existsByUsername(request.username())) {
            throw new AlreadyExistsException(ErrorCode.ACCOUNT_USERNAME_EXISTS, request.username());
        }
        if (accountRepository.existsByEmail(request.email())) {
            throw new AlreadyExistsException(ErrorCode.ACCOUNT_EMAIL_EXISTS, request.email());
        }
        Account account = new Account();
        account.setUsername(request.username());
        account.setEmail(request.email());
        account.setPassword(passwordEncoder.encode(request.password()));
        account.setRole(Role.USER); // client rol seçə bilməz
        return accountMapper.toResponse(accountRepository.save(account));
    }

    // noRollbackFor: uğursuz login sayğacı exception atılsa da bazaya yazılmalıdır (bonus)
    @Transactional(propagation = Propagation.REQUIRED, noRollbackFor = AuthenticationException.class)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication;
        try {
            // Şifrəni əl ilə müqayisə etmirik: CustomUserDetailsService + BCrypt.
            // Hesab söndürülübsə DisabledException (403 ERR-2708), bloklanıbsa LockedException (423 ERR-2709)
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.login(), request.password()));
        } catch (BadCredentialsException e) {
            // Tapılmadı və şifrə səhvdir – eyni cavab (ERR-2701). Sayğac yalnız mövcud hesab üçün artır
            accountRepository.findByUsernameOrEmail(request.login(), request.login())
                    .ifPresent(this::registerFailedLogin);
            throw e;
        }

        Account account = accountRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new BadCredentialsException("Bad credentials"));
        // Uğurlu login sayğacı sıfırlayır
        account.setFailedLoginAttempts(0);
        account.setLockedUntil(null);
        // Hər login yeni sessiyadır (sid)
        return tokenService.issuePair(account, UUID.randomUUID().toString());
    }

    // Refresh rotation + reuse detection.
    // revokeAll(...) çağırıb dərhal UnauthorizedException atırıq. Adi @Transactional RuntimeException-da rollback edərdi
    // və ləğvetmə bazaya yazılmazdı. noRollbackFor seçdik: bütün refresh bir tranzaksiyadır (rotation-da köhnə cütün
    // ləğvi ilə yeni cütün yazılması birlikdə commit/rollback olur), yalnız UnauthorizedException-da edilən dəyişikliklər
    // (revokeAll) yenə də commit olunur. REQUIRES_NEW üçün ayrıca bean lazım olardı (self-invocation proxy-dən keçmir).
    @Transactional(propagation = Propagation.REQUIRED, noRollbackFor = UnauthorizedException.class)
    public AuthResponse refresh(RefreshRequest request) {
        Claims claims = parseRefreshToken(request.refreshToken());

        if (!TokenType.REFRESH.name().equals(claims.get("type", String.class))) {
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_TYPE_MISMATCH);
        }

        Optional<TokenBlacklist> blacklisted = blacklistRepository.findByJti(claims.getId());
        if (blacklisted.isPresent()) {
            if (blacklisted.get().getReason() == RevokeReason.REFRESH_ROTATION) {
                // Artıq dəyişdirilmiş refresh yenidən gəldi: kimsə köhnə tokeni ələ keçirib.
                // Kimin haqlı olduğunu bilmək mümkün deyil – hesabın bütün tokenləri ləğv olunur
                Long accountId = blacklisted.get().getAccountId();
                blacklistService.revokeAll(accountId, RevokeReason.REFRESH_REUSE_DETECTED);
                log.warn("Refresh token reuse detected: accountId={}, sid={}", accountId, claims.get("sid", String.class));
                throw new UnauthorizedException(ErrorCode.AUTH_REFRESH_REUSED);
            }
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_REVOKED);
        }

        Account account = accountRepository.findByUsername(claims.getSubject())
                .filter(Account::isEnabled)
                .orElseThrow(() -> new ForbiddenException(ErrorCode.AUTH_ACCOUNT_DISABLED));

        String sessionId = claims.get("sid", String.class);
        blacklistService.revokeSession(sessionId, RevokeReason.REFRESH_ROTATION); // köhnə access + refresh
        return tokenService.issuePair(account, sessionId);                         // eyni sid, yeni jti-lər
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void logout(AuthPrincipal principal) {
        blacklistService.revokeSession(principal.sid(), RevokeReason.LOGOUT);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void logoutAll(AuthPrincipal principal) {
        blacklistService.revokeAll(principal.accountId(), RevokeReason.LOGOUT_ALL);
    }

    public AccountResponse me(AuthPrincipal principal) {
        return accountMapper.toResponse(findAccount(principal.accountId()));
    }

    // Aktiv sessiya = revoked olmayan və müddəti bitməyən refresh token
    public List<SessionResponse> sessions(AuthPrincipal principal) {
        return authTokenRepository.findActive(principal.accountId(), TokenType.REFRESH, Instant.now()).stream()
                .map(token -> new SessionResponse(token.getSessionId(), token.getIssuedAt(), token.getExpiresAt(),
                        token.getSessionId().equals(principal.sid())))
                .toList();
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void revokeSession(AuthPrincipal principal, String sessionId) {
        List<AuthToken> tokens = authTokenRepository.findAllBySessionIdAndRevokedFalse(sessionId);
        // Başqasının sessiyası da "tapılmadı" kimi qaytarılır (mövcudluğu açılmasın)
        boolean own = !tokens.isEmpty()
                && tokens.stream().allMatch(token -> token.getAccount().getId().equals(principal.accountId()));
        if (!own) {
            throw new NotFoundException(ErrorCode.SESSION_NOT_FOUND, sessionId);
        }
        blacklistService.revokeSession(sessionId, RevokeReason.SESSION_REVOKED);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void changePassword(AuthPrincipal principal, ChangePasswordRequest request) {
        Account account = findAccount(principal.accountId());
        if (!passwordEncoder.matches(request.oldPassword(), account.getPassword())) {
            throw new InvalidRequestException(ErrorCode.AUTH_OLD_PASSWORD_WRONG);
        }
        if (passwordEncoder.matches(request.newPassword(), account.getPassword())) {
            throw new InvalidRequestException(ErrorCode.AUTH_PASSWORD_SAME);
        }
        account.setPassword(passwordEncoder.encode(request.newPassword()));
        account.setPasswordChangedAt(Instant.now());
        // Köhnə şifrə ilə alınmış bütün tokenlər (bütün cihazlarda) ləğv olunur
        blacklistService.revokeAll(account.getId(), RevokeReason.PASSWORD_CHANGED);
    }

    private Claims parseRefreshToken(String refreshToken) {
        try {
            return jwtService.parse(refreshToken);
        } catch (ExpiredJwtException e) { // JwtException-dan əvvəl
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException e) {
            throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_INVALID);
        }
    }

    // Bonus: sayğac və bloklanma vaxtı accounts cədvəlində saxlanılır
    private void registerFailedLogin(Account account) {
        int attempts = account.getFailedLoginAttempts() + 1;
        if (attempts >= MAX_FAILED_ATTEMPTS) {
            account.setFailedLoginAttempts(0);
            account.setLockedUntil(Instant.now().plus(LOCK_DURATION));
            log.warn("Account locked for {} min after {} failed logins: username={}",
                    LOCK_DURATION.toMinutes(), MAX_FAILED_ATTEMPTS, account.getUsername());
        } else {
            account.setFailedLoginAttempts(attempts);
        }
    }

    private Account findAccount(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.ACCOUNT_NOT_FOUND, id));
    }
}
