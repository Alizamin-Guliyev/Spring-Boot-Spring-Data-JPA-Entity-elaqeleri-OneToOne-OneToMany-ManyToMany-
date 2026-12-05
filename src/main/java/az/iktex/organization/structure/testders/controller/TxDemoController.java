package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import az.iktex.organization.structure.testders.service.EnrollmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Demo: controller-də @Transactional YOXDUR, ona görə MANDATORY metod tranzaksiyasız çağırılır
// və IllegalTransactionStateException alınır (GlobalExceptionHandler 409 qaytarır).
@Tag(name = "Transaction", description = "Transaction propagation demo (MANDATORY)")
@RestController
@RequestMapping("/api/tx-demo")
@RequiredArgsConstructor
public class TxDemoController {

    private final EnrollmentService enrollmentService;

    @Operation(summary = "MANDATORY metodu tranzaksiyasız çağır", description = "Həmişə 409 (ERR-1009) qaytarır: MANDATORY metod mövcud tranzaksiya tələb edir")
    @PostMapping("/reserve-seat/{courseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reserveSeat(@PathVariable Long courseId) {
        enrollmentService.reserveSeat(courseId);
    }
}
