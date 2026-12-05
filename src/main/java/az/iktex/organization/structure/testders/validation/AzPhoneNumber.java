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
 * Azərbaycan mobil nömrəsi: +994 + operator kodu (50, 51, 55, 70, 77, 99) + 7 rəqəm.
 * Boşluqlar nəzərə alınmır. null dəyər keçərlidir (mütləqlik üçün @NotBlank istifadə edin).
 */
@Documented
@Constraint(validatedBy = AzPhoneNumberValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface AzPhoneNumber {

    String message() default ValidationMessage.Keys.AZ_PHONE;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
