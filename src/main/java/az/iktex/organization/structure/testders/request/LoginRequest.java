package az.iktex.organization.structure.testders.request;

import az.iktex.organization.structure.testders.enums.ValidationMessage;
import jakarta.validation.constraints.NotBlank;

// login – username və ya email
public record LoginRequest(
        @NotBlank(message = ValidationMessage.Keys.REQUIRED) String login,
        @NotBlank(message = ValidationMessage.Keys.REQUIRED) String password) {

    // Record-un avtomatik toString()-i şifrəni də yazır (LoggingAspect argumentləri loglayır)
    @Override
    public String toString() {
        return "LoginRequest[login=" + login + ", password=***]";
    }
}
