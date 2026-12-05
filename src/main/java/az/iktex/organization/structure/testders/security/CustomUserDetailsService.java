package az.iktex.organization.structure.testders.security;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final AccountRepository accountRepository;

    // login sahəsində həm username, həm email qəbul olunur
    // @Transactional yoxdur: login tranzaksiyasının içində UsernameNotFoundException onu rollback-only edərdi
    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        Account account = accountRepository.findByUsernameOrEmail(login, login)
                // Spring bunu BadCredentialsException-a çevirir: "tapılmadı" və "şifrə səhvdir" eyni cavabdır
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        return User.withUsername(account.getUsername())
                .password(account.getPassword())
                .roles(account.getRole().name()) // ROLE_ prefiksi avtomatik əlavə olunur
                .disabled(!account.isEnabled())
                // Bonus: bloklanma vaxtı keçməyibsə LockedException (423 ERR-2709), şifrə yoxlanmadan
                .accountLocked(account.getLockedUntil() != null && account.getLockedUntil().isAfter(Instant.now()))
                .build();
    }
}
