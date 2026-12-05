package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import az.iktex.organization.structure.testders.enums.Gender;
import az.iktex.organization.structure.testders.request.PassportRequest;
import az.iktex.organization.structure.testders.request.UserRequest;
import az.iktex.organization.structure.testders.response.PassportResponse;
import az.iktex.organization.structure.testders.response.UserResponse;
import az.iktex.organization.structure.testders.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "User", description = "İstifadəçilər və pasportlar")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "İstifadəçi yarat", description = "201 qaytarır. Validasiya xətası 400 (ERR-1000). Email artıq varsa 409 (ERR-2601)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody UserRequest request) {
        return userService.create(request);
    }

    @Operation(summary = "İstifadəçini id ilə al (pasportu ilə)", description = "Tapılmasa 404 (ERR-2600)")
    @GetMapping("/{id}")
    public UserResponse getById(@PathVariable Long id) {
        return userService.getById(id);
    }

    @Operation(summary = "İstifadəçini email ilə al", description = "Tapılmasa 404 (ERR-2600)")
    @GetMapping("/by-email")
    public UserResponse getByEmail(@RequestParam String email) {
        return userService.getByEmail(email);
    }

    @Operation(summary = "Bütün istifadəçilər (gender ilə filtr)", description = "gender yanlışdırsa 400 (ERR-1003)")
    @GetMapping
    public List<UserResponse> getAll(@RequestParam(required = false) Gender gender) {
        return userService.getAll(gender);
    }

    @Operation(summary = "Pasportu olmayan istifadəçilər", description = "Siyahı qaytarır (boş ola bilər). Gözlənilməz xəta olarsa 500 (ERR-1001)")
    @GetMapping("/without-passport")
    public List<UserResponse> getWithoutPassport() {
        return userService.getWithoutPassport();
    }

    @Operation(summary = "İstifadəçini yenilə", description = "Validasiya xətası 400 (ERR-1000). Tapılmasa 404 (ERR-2600). Email başqasındadırsa 409 (ERR-2602)")
    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserRequest request) {
        return userService.update(id, request);
    }

    @Operation(summary = "İstifadəçini sil", description = "204 qaytarır. Tapılmasa 404 (ERR-2600)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        userService.delete(id);
    }

    @Operation(summary = "İstifadəçiyə pasport əlavə et", description = "201 qaytarır. Validasiya xətası 400 (ERR-1000). Tapılmasa 404 (ERR-2600). Pasportu varsa 409 (ERR-2603), seriya nömrəsi varsa 409 (ERR-2605)")
    @PostMapping("/{id}/passport")
    @ResponseStatus(HttpStatus.CREATED)
    public PassportResponse addPassport(@PathVariable Long id, @Valid @RequestBody PassportRequest request) {
        return userService.addPassport(id, request);
    }

    @Operation(summary = "İstifadəçinin pasportu", description = "Tapılmasa 404 (ERR-2600 / ERR-2604)")
    @GetMapping("/{id}/passport")
    public PassportResponse getPassport(@PathVariable Long id) {
        return userService.getPassport(id);
    }

    @Operation(summary = "Pasportu sil", description = "204 qaytarır. Tapılmasa 404 (ERR-2600 / ERR-2604)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}/passport")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePassport(@PathVariable Long id) {
        userService.deletePassport(id);
    }
}
