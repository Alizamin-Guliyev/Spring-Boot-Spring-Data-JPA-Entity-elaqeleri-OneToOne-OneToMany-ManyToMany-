package az.iktex.organization.structure.testders.config;

import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.response.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

@Configuration
public class OpenApiConfig {

    private static final String ERROR_SCHEMA_REF = "#/components/schemas/ErrorResponse";
    private static final String BEARER_AUTH = "bearerAuth";

    private static final Map<String, String> ERROR_RESPONSES = Map.of(
            "400", "Yanlış sorğu (validasiya, format, parametr)",
            "404", "Tapılmadı",
            "409", "Konflikt (artıq var, biznes qaydası)",
            "500", "Daxili server xətası");

    // Yalnız qorunan endpoint-lərə (register/login/refresh-ə yox)
    private static final Map<String, String> AUTH_ERROR_RESPONSES = Map.of(
            "401", "Token yoxdur, yanlışdır, bitib və ya ləğv edilib (ERR-2700, ERR-2702–2705)",
            "403", "İcazə yoxdur (ERR-2707) və ya hesab söndürülüb (ERR-2708)");

    @Bean
    public OpenAPI schoolApiOpenApi() {
        return new OpenAPI()
                // Swagger UI-da Authorize düyməsi: access tokeni bir dəfə yazırsınız, bütün sorğulara əlavə olunur
                .components(new Components().addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH))
                .info(new Info()
                        .title("School API")
                        .version("1.0.0")
                        .description("Student, Course, Department, Employee, Author, Book və User/Passport modulları üçün REST API.\n\n"
                                + "Giriş: `POST /api/auth/login` → `accessToken`-i **Authorize** düyməsinə yazın.\n\n"
                                + "Dil `Accept-Language` header-i və ya `?lang=` parametri ilə seçilir (az / eng / rus), default az.\n\n"
                                + errorCodeTable()));
    }

    // Bütün endpoint-lərə Accept-Language və X-Trace-Id header-ləri, 400/404/409/500 cavabları,
    // qorunan endpoint-lərə isə 401/403 cavabları əlavə olunur
    @Bean
    public OpenApiCustomizer globalHeadersAndErrorsCustomizer() {
        return openApi -> {
            // ErrorResponse heç bir controller-in return tipi olmadığı üçün sxemi əl ilə əlavə edirik
            ModelConverters.getInstance().read(ErrorResponse.class).forEach(openApi.getComponents()::addSchemas);

            openApi.getPaths().values().forEach(pathItem -> pathItem.readOperations().forEach(operation -> {
                operation.addParametersItem(new HeaderParameter()
                        .name("Accept-Language")
                        .description("Cavab mesajlarının dili")
                        .required(false)
                        .schema(new StringSchema()._enum(List.of("az", "eng", "rus"))._default("az")));
                operation.addParametersItem(new HeaderParameter()
                        .name("X-Trace-Id")
                        .description("Sorğunun izlənməsi üçün id (8–64 simvol: hərf, rəqəm, tire). Göndərilməsə avtomatik yaranır")
                        .required(false)
                        .schema(new StringSchema().example("test-12345")));

                ApiResponses responses = operation.getResponses();
                ERROR_RESPONSES.forEach((code, description) -> responses.putIfAbsent(code, errorResponse(description)));
                // Boş @SecurityRequirements() olan (açıq) endpoint-də security = [] olur
                boolean isPublic = operation.getSecurity() != null && operation.getSecurity().isEmpty();
                if (!isPublic) {
                    AUTH_ERROR_RESPONSES.forEach((code, description) -> responses.putIfAbsent(code, errorResponse(description)));
                }
            }));
        };
    }

    private ApiResponse errorResponse(String description) {
        return new ApiResponse()
                .description(description)
                .content(new Content().addMediaType("application/json",
                        new MediaType().schema(new Schema<>().$ref(ERROR_SCHEMA_REF))));
    }

    // Bonus: xəta kodları cədvəli ErrorCode.values()-dan qurulur, enum-a yeni kod əlavə olunanda Swagger özü yenilənir
    private String errorCodeTable() {
        StringBuilder table = new StringBuilder("### Xəta kodları\n\n| Kod | HTTP | Ad | Bundle açarı |\n| --- | --- | --- | --- |\n");
        for (ErrorCode errorCode : ErrorCode.values()) {
            table.append("| ").append(errorCode.getCode())
                    .append(" | ").append(errorCode.getStatus().value())
                    .append(" | ").append(errorCode.name())
                    .append(" | ").append(errorCode.getMessageKey())
                    .append(" |\n");
        }
        return table.toString();
    }
}
