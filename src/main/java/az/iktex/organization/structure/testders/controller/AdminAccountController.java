package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.request.ChangeRoleRequest;
import az.iktex.organization.structure.testders.response.AccountResponse;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import az.iktex.organization.structure.testders.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// /api/admin/** – yalnız ADMIN (SecurityConfig)
@Tag(name = "Admin – Accounts", description = "Hesabların idarəsi (yalnız ADMIN)")
@RestController
@RequestMapping("/api/admin/accounts")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AccountService accountService;

    @Operation(summary = "Hesabların siyahısı", description = "role verilsə filter olunur")
    @GetMapping
    public List<AccountResponse> getAll(@RequestParam(required = false) Role role) {
        return accountService.getAll(role);
    }

    @Operation(summary = "Rolu dəyiş", description = "Hesabın tokenləri ləğv olunur (ADMIN_REVOKE). "
            + "Öz rolunu dəyişmək 409 (ERR-2715), tapılmasa 404 (ERR-2710)")
    @PatchMapping("/{id}/role")
    public AccountResponse changeRole(@AuthenticationPrincipal AuthPrincipal principal, @PathVariable Long id,
                                      @Valid @RequestBody ChangeRoleRequest request) {
        return accountService.changeRole(principal, id, request);
    }

    @Operation(summary = "Hesabı söndür", description = "enabled = false, bütün tokenlər ləğv olunur (ACCOUNT_DISABLED). "
            + "Özünü söndürmək 409 (ERR-2715), tapılmasa 404 (ERR-2710)")
    @PatchMapping("/{id}/disable")
    public AccountResponse disable(@AuthenticationPrincipal AuthPrincipal principal, @PathVariable Long id) {
        return accountService.disable(principal, id);
    }

    @Operation(summary = "Hesabı aktiv et", description = "Tapılmasa 404 (ERR-2710)")
    @PatchMapping("/{id}/enable")
    public AccountResponse enable(@PathVariable Long id) {
        return accountService.enable(id);
    }

    @Operation(summary = "Hesabın bütün tokenlərini ləğv et", description = "204 (ADMIN_REVOKE). Tapılmasa 404 (ERR-2710)")
    @PostMapping("/{id}/revoke-tokens")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeTokens(@PathVariable Long id) {
        accountService.revokeTokens(id);
    }
}
