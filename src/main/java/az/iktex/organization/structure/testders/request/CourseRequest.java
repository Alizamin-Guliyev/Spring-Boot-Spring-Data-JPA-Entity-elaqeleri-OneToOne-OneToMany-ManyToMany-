package az.iktex.organization.structure.testders.request;

import az.iktex.organization.structure.testders.enums.ValidationMessage;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CourseRequest(
        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Size(max = 100, message = ValidationMessage.Keys.SIZE_MAX)
        String title,

        @NotNull(message = ValidationMessage.Keys.REQUIRED)
        @Min(value = 1, message = ValidationMessage.Keys.MIN)
        @Max(value = 10, message = ValidationMessage.Keys.MAX)
        Integer credit,

        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Size(max = 50, message = ValidationMessage.Keys.SIZE_MAX)
        String teacher
) {
}
