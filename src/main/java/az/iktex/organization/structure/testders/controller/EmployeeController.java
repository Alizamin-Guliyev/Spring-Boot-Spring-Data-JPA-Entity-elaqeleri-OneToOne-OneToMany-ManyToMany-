package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import az.iktex.organization.structure.testders.request.EmployeeRequest;
import az.iktex.organization.structure.testders.request.TransferRequest;
import az.iktex.organization.structure.testders.response.EmployeeResponse;
import az.iktex.organization.structure.testders.service.EmployeeService;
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

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "Employee", description = "İşçilər, maaş və transfer")
@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @Operation(summary = "İşçi yarat", description = "201 qaytarır. Validasiya xətası 400 (ERR-1000). Departament tapılmasa 404 (ERR-2200). Belə işçi varsa 409 (ERR-2301)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeResponse create(@Valid @RequestBody EmployeeRequest request) {
        return employeeService.create(request);
    }

    @Operation(summary = "İşçini id ilə al", description = "Tapılmasa 404 (ERR-2300)")
    @GetMapping("/{id}")
    public EmployeeResponse getById(@PathVariable Long id) {
        return employeeService.getById(id);
    }

    @Operation(summary = "Departamentin işçiləri", description = "Departament tapılmasa 404 (ERR-2200)")
    @GetMapping("/department/{departmentId}")
    public List<EmployeeResponse> getByDepartment(@PathVariable Long departmentId) {
        return employeeService.getByDepartment(departmentId);
    }

    @Operation(summary = "Maaş aralığına görə işçilər", description = "min > max olarsa 400 (ERR-2302). Parametr yoxdursa 400 (ERR-1004)")
    @GetMapping("/salary-range")
    public List<EmployeeResponse> getBySalaryRange(@RequestParam BigDecimal min, @RequestParam BigDecimal max) {
        return employeeService.getBySalaryRange(min, max);
    }

    @Operation(summary = "Departamentin orta maaşı", description = "Departament tapılmasa 404 (ERR-2200)")
    @GetMapping("/department/{id}/average-salary")
    public BigDecimal getAverageSalary(@PathVariable Long id) {
        return employeeService.getAverageSalary(id);
    }

    // Hissə C – REQUIRED + REQUIRES_NEW ssenarisi
    @Operation(summary = "İşçini başqa departamentə köçür və maaşını artır", description = "REQUIRED propagation. Validasiya xətası 400 (ERR-1000), artım faizi ≤ 0 olarsa 400 (ERR-2304). Tapılmasa 404 (ERR-2300 / ERR-2200). Yeni maaş limiti keçirsə 409 (ERR-2303)")
    @PostMapping("/{id}/transfer")
    public EmployeeResponse transfer(@PathVariable Long id, @Valid @RequestBody TransferRequest request) {
        return employeeService.transfer(id, request);
    }

    @Operation(summary = "İşçini yenilə", description = "Validasiya xətası 400 (ERR-1000). Tapılmasa 404 (ERR-2300 / ERR-2200). Belə işçi varsa 409 (ERR-2301)")
    @PutMapping("/{id}")
    public EmployeeResponse update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return employeeService.update(id, request);
    }

    @Operation(summary = "İşçini sil", description = "204 qaytarır. Tapılmasa 404 (ERR-2300)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        employeeService.delete(id);
    }
}
