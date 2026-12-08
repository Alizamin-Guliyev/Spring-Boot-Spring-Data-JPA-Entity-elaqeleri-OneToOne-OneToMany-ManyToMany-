package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.entity.TokenBlacklist;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.repository.TokenBlacklistRepository;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private final TokenBlacklistRepository blacklistRepository;
    private final AuthTokenRepository authTokenRepository;

    // Bonus: isBlacklisted nəticəsi 1 dəqiqə yaddaşda saxlanır (hər sorğuda bazaya getməmək üçün).
    // Niyə qısa TTL – README, "Blacklist cache" bölməsi
    private final Cache<String, Boolean> blacklistCache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(1))
            .maximumSize(100_000)
            .build();

    // auth_tokens-də revoked = true yazılır və token_blacklist-ə sətir əlavə olunur
    @Transactional(propagation = Propagation.REQUIRED)
    public void blacklist(AuthToken token, RevokeReason reason) {
        // idempotent: artıq blacklist-dədirsə heç nə etmirik
        if (blacklistRepository.existsByJti(token.getJti())) {
            return;
        }
        Instant now = Instant.now();
        if (!token.isRevoked()) {
            token.setRevoked(true); // dirty checking, save() lazım deyil
            token.setRevokedAt(now);
            token.setRevokeReason(reason);
        }
        // Müddəti keçmiş token onsuz da işləmir – blacklist-ə yazmırıq
        if (token.getExpiresAt().isBefore(now)) {
            return;
        }

        TokenBlacklist entry = new TokenBlacklist();
        entry.setJti(token.getJti());
        entry.setAccountId(token.getAccount().getId());
        entry.setTokenType(token.getTokenType());
        entry.setReason(reason);
        entry.setExpiresAt(token.getExpiresAt());
        try {
            blacklistRepository.saveAndFlush(entry);
        } catch (DataIntegrityViolationException e) {
            // İki paralel logout eyni jti-ni yazdı (uk_blacklist_jti) – token onsuz da blacklist-dədir, 409 deyil
            log.debug("Token already blacklisted: jti={}", token.getJti());
        }
        // Cache dərhal yenilənir ki, logout bu nüsxədə gözləmədən təsir etsin
        blacklistCache.put(token.getJti(), Boolean.TRUE);
    }

    // Sessiyanın (sid) bütün aktiv tokenləri: access + refresh
    @Transactional(propagation = Propagation.REQUIRED)
    public int revokeSession(String sessionId, RevokeReason reason) {
        return revoke(authTokenRepository.findAllBySessionIdAndRevokedFalse(sessionId), reason);
    }

    // Hesabın bütün aktiv tokenləri (bütün sessiyalar)
    @Transactional(propagation = Propagation.REQUIRED)
    public int revokeAll(Long accountId, RevokeReason reason) {
        return revoke(authTokenRepository.findAllByAccountIdAndRevokedFalse(accountId), reason);
    }

    // Filter hər qorunan sorğuda çağırır: existsByJti (unique index sayəsində sürətli) + cache
    public boolean isBlacklisted(String jti) {
        return blacklistCache.get(jti, blacklistRepository::existsByJti);
    }

    private int revoke(List<AuthToken> tokens, RevokeReason reason) {
        tokens.forEach(token -> blacklist(token, reason));
        log.info("Revoked {} token(s), reason={}", tokens.size(), reason);
        return tokens.size();
    }
}
