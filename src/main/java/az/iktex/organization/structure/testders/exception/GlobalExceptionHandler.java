package az.iktex.organization.structure.testders.exception;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(EntityNotFoundException.class)
    public ProblemDetail handleNotFound(EntityNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequest(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleConflict(IllegalStateException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    // Hissə D: PostgreSQL "could not serialize access ..." (SQLSTATE 40001) – paralel tranzaksiya konflikti
    @ExceptionHandler(ConcurrencyFailureException.class)
    public ProblemDetail handleConcurrencyFailure(ConcurrencyFailureException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Concurrent update conflict, please retry: " + ex.getMostSpecificCause().getMessage());
    }

    // MANDATORY metod tranzaksiyasız çağırılanda
    @ExceptionHandler(IllegalTransactionStateException.class)
    public ProblemDetail handleIllegalTransactionState(IllegalTransactionStateException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "This operation must run inside an existing transaction: " + ex.getMessage());
    }
}
