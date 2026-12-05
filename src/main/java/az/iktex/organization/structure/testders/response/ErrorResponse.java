package az.iktex.organization.structure.testders.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Map;

@Schema(description = "Bütün xətalar üçün eyni formatlı cavab")
public record ErrorResponse(
        @Schema(description = "HTTP status kodu", example = "404")
        int status,

        @Schema(description = "Unikal xəta kodu (ErrorCode enum-u)", example = "ERR-2000")
        String code,

        @Schema(description = "Seçilmiş dildə xəta mesajı", example = "Student not found: 99999")
        String message,

        @Schema(description = "Yalnız validasiyada dolu: sahə → mesaj", example = "{\"name\": \"This field is required\"}")
        Map<String, String> errors,

        @Schema(description = "Sorğunun traceId-si, X-Trace-Id header-i ilə eyni", example = "test-12345")
        String traceId,

        @Schema(description = "Xətanın baş verdiyi vaxt", example = "2026-11-03T09:58:08.290767")
        LocalDateTime timestamp
) {
}
