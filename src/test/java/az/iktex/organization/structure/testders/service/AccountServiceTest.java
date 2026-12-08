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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private AccountMapper accountMapper;
    @Mock
    private TokenBlacklistService blacklistService;

    @InjectMocks
    private AccountService accountService;

    private final AuthPrincipal admin = new AuthPrincipal(1L, "admin", Role.ADMIN, "jti", "sid");
    private final AccountResponse response = mock(AccountResponse.class);

    private static Account account(Role role, boolean enabled) {
        Account account = new Account();
        account.setId(2L);
        account.setRole(role);
        account.setEnabled(enabled);
        return account;
    }

    @Test
    void getAll_withoutRole_returnsAllAccounts() {
        List<Account> accounts = List.of(account(Role.USER, true));
        List<AccountResponse> responses = List.of(response);
        when(accountRepository.findAllByOrderById()).thenReturn(accounts);
        when(accountMapper.toResponseList(accounts)).thenReturn(responses);

        assertThat(accountService.getAll(null)).isSameAs(responses);
        verify(accountRepository, never()).findAllByRoleOrderById(any());
    }

    @Test
    void getAll_withRole_filtersByRole() {
        List<Account> accounts = List.of(account(Role.MANAGER, true));
        List<AccountResponse> responses = List.of(response);
        when(accountRepository.findAllByRoleOrderById(Role.MANAGER)).thenReturn(accounts);
        when(accountMapper.toResponseList(accounts)).thenReturn(responses);

        assertThat(accountService.getAll(Role.MANAGER)).isSameAs(responses);
        verify(accountRepository, never()).findAllByOrderById();
    }

    @Test
    void changeRole_changesRoleAndRevokesTokens() {
        Account account = account(Role.USER, true);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(account));
        when(accountMapper.toResponse(account)).thenReturn(response);

        assertThat(accountService.changeRole(admin, 2L, new ChangeRoleRequest(Role.MANAGER))).isSameAs(response);
        assertThat(account.getRole()).isEqualTo(Role.MANAGER);
        verify(blacklistService).revokeAll(2L, RevokeReason.ADMIN_REVOKE);
    }

    @Test
    void changeRole_throwsWhenAdminChangesOwnRole() {
        assertThatThrownBy(() -> accountService.changeRole(admin, 1L, new ChangeRoleRequest(Role.USER)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ACCOUNT_SELF_MODIFICATION);
        verify(accountRepository, never()).findById(anyLong());
        verify(blacklistService, never()).revokeAll(anyLong(), any());
    }

    @Test
    void changeRole_throwsWhenAccountNotFound() {
        when(accountRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.changeRole(admin, 2L, new ChangeRoleRequest(Role.MANAGER)))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(blacklistService, never()).revokeAll(anyLong(), any());
    }

    @Test
    void disable_disablesAccountAndRevokesTokens() {
        Account account = account(Role.USER, true);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(account));
        when(accountMapper.toResponse(account)).thenReturn(response);

        assertThat(accountService.disable(admin, 2L)).isSameAs(response);
        assertThat(account.isEnabled()).isFalse();
        verify(blacklistService).revokeAll(2L, RevokeReason.ACCOUNT_DISABLED);
    }

    @Test
    void disable_throwsWhenAdminDisablesSelf() {
        assertThatThrownBy(() -> accountService.disable(admin, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ACCOUNT_SELF_MODIFICATION);
        verify(blacklistService, never()).revokeAll(anyLong(), any());
    }

    @Test
    void enable_enablesAccount() {
        Account account = account(Role.USER, false);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(account));
        when(accountMapper.toResponse(account)).thenReturn(response);

        assertThat(accountService.enable(2L)).isSameAs(response);
        assertThat(account.isEnabled()).isTrue();
    }

    @Test
    void enable_throwsWhenAccountNotFound() {
        when(accountRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.enable(2L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
    }

    @Test
    void revokeTokens_revokesAllTokensOfAccount() {
        when(accountRepository.findById(2L)).thenReturn(Optional.of(account(Role.USER, true)));

        accountService.revokeTokens(2L);

        verify(blacklistService).revokeAll(2L, RevokeReason.ADMIN_REVOKE);
    }

    @Test
    void revokeTokens_throwsWhenAccountNotFound() {
        when(accountRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.revokeTokens(2L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(blacklistService, never()).revokeAll(anyLong(), any());
    }
}
