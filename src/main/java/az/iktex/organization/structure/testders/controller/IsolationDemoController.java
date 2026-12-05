package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.response.EmployeeResponse;
import az.iktex.organization.structure.testders.response.SalaryReportResponse;
import az.iktex.organization.structure.testders.response.StudentResponse;
import az.iktex.organization.structure.testders.service.IsolationDemoService;
import az.iktex.organization.structure.testders.service.RetryService;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.function.Supplier;

@Tag(name = "Isolation", description = "Transaction isolation səviyyələri üçün demo endpoint-lər")
@RestController
@RequestMapping("/api/isolation")
@RequiredArgsConstructor
public class IsolationDemoController {

    private final IsolationDemoService isolationDemoService;
    private final RetryService retryService;

    // D1 – Non-repeatable read: READ_COMMITTED vs REPEATABLE_READ
    @Operation(summary = "D1: orta maaşı iki dəfə oxu (non-repeatable read)", description = "Dəstəklənməyən isolation olarsa 400 (ERR-1010)")
    @GetMapping("/departments/{id}/salary-report")
    public SalaryReportResponse salaryReport(@PathVariable Long id,
                                             @RequestParam Isolation isolation,
                                             @RequestParam(defaultValue = "0") long delayMs) {
        return switch (isolation) {
            case READ_COMMITTED -> isolationDemoService.salaryReportReadCommitted(id, delayMs);
            case REPEATABLE_READ -> isolationDemoService.salaryReportRepeatableRead(id, delayMs);
            default -> throw unsupported(isolation);
        };
    }

    // D2 – Lost update: READ_COMMITTED vs REPEATABLE_READ
    @Operation(summary = "D2: maaşı artır (lost update)", description = "Dəstəklənməyən isolation olarsa 400 (ERR-1010). Tapılmasa 404 (ERR-2300). Paralel konflikt olarsa 409 (ERR-1008)")
    @PostMapping("/employees/{id}/raise")
    public EmployeeResponse raise(@PathVariable Long id,
                                  @RequestParam BigDecimal amount,
                                  @RequestParam Isolation isolation,
                                  @RequestParam(defaultValue = "0") long delayMs,
                                  @RequestParam(defaultValue = "false") boolean retry) {
        Supplier<EmployeeResponse> action = switch (isolation) {
            case READ_COMMITTED -> () -> isolationDemoService.raiseReadCommitted(id, amount, delayMs);
            case REPEATABLE_READ -> () -> isolationDemoService.raiseRepeatableRead(id, amount, delayMs);
            default -> throw unsupported(isolation);
        };
        return retry ? retryService.retry(action) : action.get();
    }

    // D3 – Write skew: REPEATABLE_READ vs SERIALIZABLE
    @Operation(summary = "D3: kursa yaz (write skew)", description = "Dəstəklənməyən isolation olarsa 400 (ERR-1010). Tapılmasa 404 (ERR-2100 / ERR-2000). Artıq yazılıbsa 409 (ERR-2001), kurs doludursa 409 (ERR-2103), paralel konflikt olarsa 409 (ERR-1008)")
    @PostMapping("/courses/{courseId}/enroll/{studentId}")
    public StudentResponse enroll(@PathVariable Long courseId,
                                  @PathVariable Long studentId,
                                  @RequestParam Isolation isolation,
                                  @RequestParam(defaultValue = "0") long delayMs,
                                  @RequestParam(defaultValue = "false") boolean retry) {
        Supplier<StudentResponse> action = switch (isolation) {
            case REPEATABLE_READ -> () -> isolationDemoService.enrollRepeatableRead(courseId, studentId, delayMs);
            case SERIALIZABLE -> () -> isolationDemoService.enrollSerializable(courseId, studentId, delayMs);
            default -> throw unsupported(isolation);
        };
        return retry ? retryService.retry(action) : action.get();
    }

    private InvalidRequestException unsupported(Isolation isolation) {
        return new InvalidRequestException(ErrorCode.ISOLATION_NOT_SUPPORTED, isolation);
    }
}
