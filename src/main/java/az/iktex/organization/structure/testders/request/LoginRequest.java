package az.iktex.organization.structure.testders.request;

import az.iktex.organization.structure.testders.enums.ValidationMessage;
import jakarta.validation.constraints.NotBlank;

// login – username və ya email
public record LoginRequest(
        @NotBlank(message = ValidationMessage.Keys.REQUIRED) String login,
        @NotBlank(message = ValidationMessage.Keys.REQUIRED) String password) {
}
