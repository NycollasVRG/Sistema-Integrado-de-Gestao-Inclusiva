package com.br.CLAI.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = {
        DataAnoValidoLocalDateValidator.class,
        DataAnoValidoLocalDateTimeValidator.class
})
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface DataAnoValido {

    String message() default "Informe uma data válida com ano de 4 dígitos (entre 1900 e 2100)";

    int anoMinimo() default 1900;

    int anoMaximo() default 2100;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
