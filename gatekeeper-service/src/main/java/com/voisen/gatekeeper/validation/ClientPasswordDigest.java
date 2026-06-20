package com.voisen.gatekeeper.validation;

import com.voisen.gatekeeper.security.AdminPasswordEncoder;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = ClientPasswordDigest.ClientPasswordDigestValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ClientPasswordDigest {

    String message() default "Invalid password digest";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class ClientPasswordDigestValidator implements ConstraintValidator<ClientPasswordDigest, String> {

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            if (value == null || value.isBlank()) {
                return false;
            }
            return AdminPasswordEncoder.CLIENT_DIGEST_PATTERN.matcher(value).matches();
        }
    }
}
