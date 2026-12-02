package com.br.CLAI.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = PeriodoLetivoValidoValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface PeriodoLetivoValido {

    String message() default "Informe o período no formato AAAA.1 ou AAAA.2 (ex.: 2026.1)";

    int anoMinimo() default 1900;

    int anoMaximo() default 2100;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
