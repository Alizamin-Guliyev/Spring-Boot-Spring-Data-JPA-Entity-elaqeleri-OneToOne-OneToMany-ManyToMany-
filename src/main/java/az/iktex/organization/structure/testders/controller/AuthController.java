package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.request.ChangePasswordRequest;
import az.iktex.organization.structure.testders.request.LoginRequest;
import az.iktex.organization.structure.testders.request.RefreshRequest;
import az.iktex.organization.structure.testders.request.RegisterRequest;
import az.iktex.organization.structure.testders.response.AccountResponse;
import az.iktex.organization.structure.testders.response.AuthResponse;
import az.iktex.organization.structure.testders.response.SessionResponse;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import az.iktex.organization.structure.testders.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Auth", description = "Qeydiyyat, giriş, tokenlər və sessiyalar")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Qeydiyyat", description = "201 + hesab (rol həmişə USER). Validasiya xətası 400 (ERR-1000). "
            + "Username varsa 409 (ERR-2711), email varsa 409 (ERR-2712)")
    @SecurityRequirements() // açıq endpoint – Swagger-də kilid ikonu yoxdur
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @Operation(summary = "Giriş (username və ya email)", description = "Access + refresh token, yeni sessiya. "
            + "Login və ya şifrə səhvdirsə 401 (ERR-2701), hesab söndürülübsə 403 (ERR-2708), "
            + "5 uğursuz cəhddən sonra 15 dəqiqə 423 (ERR-2709)")
    @SecurityRequirements() // açıq endpoint – Swagger-də kilid ikonu yoxdur
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @Operation(summary = "Tokenləri yenilə (rotation)", description = "Yeni cüt (eyni sessiya), köhnə cüt ləğv olunur. "
            + "Bitib 401 (ERR-2702), yanlışdır 401 (ERR-2703), ləğv edilib 401 (ERR-2704), access token göndərilib 401 (ERR-2705), "
            + "köhnə refresh təkrar gəlib 401 (ERR-2706, bütün sessiyalar bağlanır), hesab söndürülüb 403 (ERR-2708)")
    @SecurityRequirements() // açıq endpoint – Swagger-də kilid ikonu yoxdur
    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request);
    }

    @Operation(summary = "Çıxış (cari sessiya)", description = "204. Cari sessiyanın access və refresh tokeni ləğv olunur")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal AuthPrincipal principal) {
        authService.logout(principal);
    }

    @Operation(summary = "Bütün cihazlardan çıxış", description = "204. Hesabın bütün sessiyaları ləğv olunur")
    @PostMapping("/logout-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logoutAll(@AuthenticationPrincipal AuthPrincipal principal) {
        authService.logoutAll(principal);
    }

    @Operation(summary = "Cari hesab")
    @GetMapping("/me")
    public AccountResponse me(@AuthenticationPrincipal AuthPrincipal principal) {
        return authService.me(principal);
    }

    @Operation(summary = "Aktiv sessiyalar", description = "current = true – cari sorğunun sessiyası")
    @GetMapping("/sessions")
    public List<SessionResponse> sessions(@AuthenticationPrincipal AuthPrincipal principal) {
        return authService.sessions(principal);
    }

    @Operation(summary = "Sessiyanı ləğv et (başqa cihazdan çıxış)", description = "204. Tapılmasa və ya başqasınındırsa 404 (ERR-2716)")
    @DeleteMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeSession(@AuthenticationPrincipal AuthPrincipal principal, @PathVariable String sessionId) {
        authService.revokeSession(principal, sessionId);
    }

    @Operation(summary = "Şifrəni dəyiş", description = "204. Bütün tokenlər ləğv olunur. Köhnə şifrə səhvdir 400 (ERR-2713), "
            + "yeni şifrə köhnə ilə eynidir 400 (ERR-2714), zəif şifrə 400 (ERR-1000)")
    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal AuthPrincipal principal,
                               @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(principal, request);
    }
}
