package az.iktex.organization.structure.testders.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class StrongPasswordValidator implements ConstraintValidator<StrongPassword, String> {

    // (?=.*\p{Lu}) – ən az 1 böyük hərf, (?=.*\p{Ll}) – 1 kiçik hərf, (?=.*\d) – 1 rəqəm, .{8,} – ən az 8 simvol
    private static final Pattern STRONG = Pattern.compile("^(?=.*\\p{Lu})(?=.*\\p{Ll})(?=.*\\d).{8,}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value != null && STRONG.matcher(value).matches();
    }
}
