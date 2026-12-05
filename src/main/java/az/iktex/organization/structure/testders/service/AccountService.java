package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.AccountMapper;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import az.iktex.organization.structure.testders.request.ChangeRoleRequest;
import az.iktex.organization.structure.testders.response.AccountResponse;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Admin əməliyyatları
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountMapper accountMapper;
    private final TokenBlacklistService blacklistService;

    public List<AccountResponse> getAll(Role role) {
        List<Account> accounts = role == null
                ? accountRepository.findAllByOrderById()
                : accountRepository.findAllByRoleOrderById(role);
        return accountMapper.toResponseList(accounts);
    }

    // Tokenlər ləğv olunur ki, istifadəçi yeni rolla yenidən daxil olsun
    @Transactional(propagation = Propagation.REQUIRED)
    public AccountResponse changeRole(AuthPrincipal admin, Long id, ChangeRoleRequest request) {
        checkNotSelf(admin, id);
        Account account = findAccount(id);
        account.setRole(request.role());
        blacklistService.revokeAll(id, RevokeReason.ADMIN_REVOKE);
        return accountMapper.toResponse(account);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public AccountResponse disable(AuthPrincipal admin, Long id) {
        checkNotSelf(admin, id);
        Account account = findAccount(id);
        account.setEnabled(false);
        blacklistService.revokeAll(id, RevokeReason.ACCOUNT_DISABLED);
        return accountMapper.toResponse(account);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public AccountResponse enable(Long id) {
        Account account = findAccount(id);
        account.setEnabled(true);
        return accountMapper.toResponse(account);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void revokeTokens(Long id) {
        findAccount(id);
        blacklistService.revokeAll(id, RevokeReason.ADMIN_REVOKE);
    }

    // Admin özünü söndürə və öz rolunu dəyişə bilməz (sistemdə ADMIN-siz qalmamaq üçün)
    private void checkNotSelf(AuthPrincipal admin, Long id) {
        if (admin.accountId().equals(id)) {
            throw new BusinessException(ErrorCode.ACCOUNT_SELF_MODIFICATION);
        }
    }

    private Account findAccount(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.ACCOUNT_NOT_FOUND, id));
    }
}
