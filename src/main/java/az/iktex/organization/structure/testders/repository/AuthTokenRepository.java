package az.iktex.organization.structure.testders.repository;

import az.iktex.organization.structure.testders.entity.AuthToken;
import az.iktex.organization.structure.testders.enums.TokenType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {

    Optional<AuthToken> findByJti(String jti);

    List<AuthToken> findAllBySessionIdAndRevokedFalse(String sessionId);

    List<AuthToken> findAllByAccountIdAndRevokedFalse(Long accountId);

    // Aktiv sessiya = revoked olmayan və müddəti bitməyən REFRESH token
    @Query("""
            select t from AuthToken t
            where t.account.id = :accountId
              and t.tokenType = :type
              and t.revoked = false
              and t.expiresAt > :now
            order by t.issuedAt desc
            """)
    List<AuthToken> findActive(@Param("accountId") Long accountId,
                               @Param("type") TokenType type,
                               @Param("now") Instant now);

    @Modifying
    @Query("delete from AuthToken t where t.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);
}
