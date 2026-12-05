package az.iktex.organization.structure.testders.security.jwt;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.exception.BaseException;
import az.iktex.organization.structure.testders.exception.ForbiddenException;
import az.iktex.organization.structure.testders.exception.UnauthorizedException;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import az.iktex.organization.structure.testders.service.TokenBlacklistService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER = "Bearer ";
    private static final String USERNAME_KEY = "username";

    // Açıq auth endpoint-ləri: header-də köhnə/bitmiş access token qalsa belə login və refresh işləsin
    private static final Set<String> SKIP_PATHS = Set.of("/api/auth/register", "/api/auth/login", "/api/auth/refresh");

    private final JwtService jwtService;
    private final TokenBlacklistService blacklistService;
    private final AccountRepository accountRepository;
    private final HandlerExceptionResolver resolver;

    public JwtAuthenticationFilter(JwtService jwtService,
                                   TokenBlacklistService blacklistService,
                                   AccountRepository accountRepository,
                                   @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.jwtService = jwtService;
        this.blacklistService = blacklistService;
        this.accountRepository = accountRepository;
        this.resolver = resolver;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return SKIP_PATHS.contains(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // 1. Bearer yoxdursa heç nə etmirik; URL qorunursa EntryPoint 401 ERR-2700 qaytaracaq
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER)) {
            chain.doFilter(request, response);
            return;
        }

        try {
            // 2-3. imza + issuer + exp
            Claims claims = jwtService.parse(header.substring(BEARER.length()));

            // 4. refresh token ilə API-yə müraciət etmək olmaz
            if (!TokenType.ACCESS.name().equals(claims.get("type", String.class))) {
                throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_TYPE_MISMATCH);
            }

            // 5. imza və müddət düzgün olsa belə, jti blacklist-dədirsə token etibarsızdır (logout, şifrə dəyişmə ...)
            if (blacklistService.isBlacklisted(claims.getId())) {
                throw new UnauthorizedException(ErrorCode.AUTH_TOKEN_REVOKED);
            }

            // 6. hesab mövcud və enabled olmalıdır; rol tokendən yox, bazadan götürülür
            Account account = accountRepository.findByUsername(claims.getSubject())
                    .filter(Account::isEnabled)
                    .orElseThrow(() -> new ForbiddenException(ErrorCode.AUTH_ACCOUNT_DISABLED));

            // 7. SecurityContext <- AuthPrincipal + ROLE_xxx (hasRole("ADMIN") ROLE_ prefiksini özü əlavə edir)
            AuthPrincipal principal = new AuthPrincipal(account.getId(), account.getUsername(), account.getRole(),
                    claims.getId(), claims.get("sid", String.class));
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole().name())));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            MDC.put(USERNAME_KEY, account.getUsername());
        } catch (ExpiredJwtException e) { // JwtException-dan ƏVVƏL, çünki onun alt sinfidir
            fail(request, response, new UnauthorizedException(ErrorCode.AUTH_TOKEN_EXPIRED));
            return;
        } catch (JwtException | IllegalArgumentException e) {
            fail(request, response, new UnauthorizedException(ErrorCode.AUTH_TOKEN_INVALID));
            return;
        } catch (BaseException e) {
            fail(request, response, e);
            return;
        }

        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(USERNAME_KEY);
        }
    }

    // Filter-də atılan exception @RestControllerAdvice-a çatmır, ona görə resolver-ə ötürülür -> GlobalExceptionHandler
    private void fail(HttpServletRequest request, HttpServletResponse response, Exception ex) {
        SecurityContextHolder.clearContext();
        resolver.resolveException(request, response, null, ex);
    }
}
