package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.enums.TokenType;
import az.iktex.organization.structure.testders.repository.AuthTokenRepository;
import az.iktex.organization.structure.testders.response.AuthResponse;
import az.iktex.organization.structure.testders.security.jwt.IssuedToken;
import az.iktex.organization.structure.testders.security.jwt.JwtProperties;
import az.iktex.organization.structure.testders.security.jwt.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Token cütünü yaradan və auth_tokens-ə yazan yeganə yer (login və refresh bunu çağırır)
@Service
@RequiredArgsConstructor
public class TokenService {

    private static final String TOKEN_TYPE = "Bearer";

    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final AuthTokenRepository authTokenRepository;

    @Transactional(propagation = Propagation.REQUIRED)
    public AuthResponse issuePair(Account account, String sessionId) {
        IssuedToken access = jwtService.generate(account, TokenType.ACCESS, sessionId);
        IssuedToken refresh = jwtService.generate(account, TokenType.REFRESH, sessionId);
        // Bazaya tokenin özü yox, yalnız jti yazılır
        authTokenRepository.saveAll(List.of(toEntity(account, sessionId, access), toEntity(account, sessionId, refresh)));
        return new AuthResponse(TOKEN_TYPE,
                access.value(), jwtProperties.accessTokenTtl().toSeconds(),
                refresh.value(), jwtProperties.refreshTokenTtl().toSeconds());
    }

    private AuthToken toEntity(Account account, String sessionId, IssuedToken issued) {
        AuthToken token = new AuthToken();
        token.setJti(issued.jti());
        token.setSessionId(sessionId);
        token.setTokenType(issued.type());
        token.setAccount(account);
        token.setIssuedAt(issued.issuedAt());
        token.setExpiresAt(issued.expiresAt());
        return token;
    }
}
