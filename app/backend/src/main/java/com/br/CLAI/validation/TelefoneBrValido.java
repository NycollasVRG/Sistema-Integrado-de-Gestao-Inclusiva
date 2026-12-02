package com.br.CLAI.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = TelefoneBrValidoValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface TelefoneBrValido {

    String message() default "Informe um telefone brasileiro válido com DDD, ex.: (83) 99999-0000 ou (83) 3222-0000";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
