package az.iktex.organization.structure.testders.validation;

import az.iktex.organization.structure.testders.enums.ValidationMessage;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Güclü şifrə: ən az 8 simvol, ən az 1 böyük hərf, 1 kiçik hərf və 1 rəqəm.
 * null dəyər keçərsizdir.
 */
@Documented
@Constraint(validatedBy = StrongPasswordValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface StrongPassword {

    String message() default ValidationMessage.Keys.PASSWORD_STRONG;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
