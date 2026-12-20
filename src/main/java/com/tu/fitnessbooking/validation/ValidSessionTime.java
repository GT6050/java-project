package com.tu.fitnessbooking.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Documented
@Constraint(validatedBy = SessionTimeValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidSessionTime {

    String message() default "endsAt must be 30 to 180 minutes after startsAt";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

}
