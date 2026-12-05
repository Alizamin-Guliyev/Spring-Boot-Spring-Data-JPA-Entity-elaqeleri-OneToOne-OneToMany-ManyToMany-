package az.iktex.organization.structure.testders.response;

import java.time.LocalDateTime;
import java.util.Map;

public record ErrorResponse(
        int status,
        String code,                 // ERR-2000
        String message,              // seçilmiş dildə
        Map<String, String> errors,  // yalnız validasiyada dolu
        String traceId,              // X-Trace-Id ilə eyni
        LocalDateTime timestamp
) {
}
