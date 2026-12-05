package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import az.iktex.organization.structure.testders.request.DepartmentRequest;
import az.iktex.organization.structure.testders.response.DepartmentResponse;
import az.iktex.organization.structure.testders.service.DepartmentService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Department", description = "Departamentlər")
@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentService departmentService;

    @Operation(summary = "Departament yarat", description = "201 qaytarır. Validasiya xətası 400 (ERR-1000). Eyni adda departament varsa 409 (ERR-2201)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentResponse create(@Valid @RequestBody DepartmentRequest request) {
        return departmentService.create(request);
    }

    @Operation(summary = "Departamenti id ilə al (işçiləri ilə)", description = "Tapılmasa 404 (ERR-2200)")
    @GetMapping("/{id}")
    public DepartmentResponse getById(@PathVariable Long id) {
        return departmentService.getById(id);
    }

    @Operation(summary = "Bütün departamentlər", description = "Siyahı qaytarır (boş ola bilər). Gözlənilməz xəta olarsa 500 (ERR-1001)")
    @GetMapping
    public List<DepartmentResponse> getAll() {
        return departmentService.getAll();
    }

    @Operation(summary = "İşçisi olmayan departamentlər", description = "Siyahı qaytarır (boş ola bilər). Gözlənilməz xəta olarsa 500 (ERR-1001)")
    @GetMapping("/without-employees")
    public List<DepartmentResponse> getWithoutEmployees() {
        return departmentService.getWithoutEmployees();
    }

    @Operation(summary = "Departamenti yenilə", description = "Validasiya xətası 400 (ERR-1000). Tapılmasa 404 (ERR-2200). Ad başqa departamentdədirsə 409 (ERR-2202)")
    @PutMapping("/{id}")
    public DepartmentResponse update(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        return departmentService.update(id, request);
    }

    @Operation(summary = "Departamenti sil", description = "204 qaytarır. Tapılmasa 404 (ERR-2200). İşçiləri varsa 409 (ERR-2203)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        departmentService.delete(id);
    }
}
