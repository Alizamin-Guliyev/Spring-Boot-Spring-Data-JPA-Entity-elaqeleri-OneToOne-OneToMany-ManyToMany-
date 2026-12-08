package az.iktex.organization.structure.testders.entity;

import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.enums.TokenType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

// Ləğv edilmiş, amma müddəti bitməmiş tokenlər. Kiçik və indeksli saxlanır (cleanup job köhnələri silir)
@Entity
@Table(name = "token_blacklist",
        uniqueConstraints = @UniqueConstraint(name = "uk_blacklist_jti", columnNames = "jti"),
        indexes = @Index(name = "idx_blacklist_expires_at", columnList = "expires_at"))
@Getter
@Setter
@NoArgsConstructor
public class TokenBlacklist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "jti", nullable = false, length = 36)
    private String jti;

    // FK fk_blacklist_account bazadadır; filter-ə hesab lazım olmadığı üçün əlaqə yox, sadəcə id
    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "token_type", length = 10)
    private TokenType tokenType;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false, length = 30)
    private RevokeReason reason;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @CreationTimestamp
    @Column(name = "blacklisted_at", nullable = false, updatable = false)
    private Instant blacklistedAt;
}
