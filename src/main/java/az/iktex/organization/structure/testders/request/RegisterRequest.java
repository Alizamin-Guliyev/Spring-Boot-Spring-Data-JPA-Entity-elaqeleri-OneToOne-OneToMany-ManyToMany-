package az.iktex.organization.structure.testders.request;

import az.iktex.organization.structure.testders.enums.ValidationMessage;
import az.iktex.organization.structure.testders.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Rol göndərilmir – yeni hesab həmişə USER olur
public record RegisterRequest(
        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Size(min = 3, max = 50, message = ValidationMessage.Keys.SIZE_RANGE)
        @Pattern(regexp = "^[\\p{L}0-9._]+$", message = ValidationMessage.Keys.USERNAME_PATTERN)
        String username,

        @NotBlank(message = ValidationMessage.Keys.REQUIRED)
        @Email(message = ValidationMessage.Keys.EMAIL)
        @Size(max = 100, message = ValidationMessage.Keys.SIZE_MAX)
        String email,

        @StrongPassword
        String password
) {

    @Override
    public String toString() {
        return "RegisterRequest[username=" + username + ", email=" + email + ", password=***]";
    }
}
