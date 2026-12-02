package com.br.CLAI.validation;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidadoresFormularioTest {

    private static Validator validator;

    private record ExemploDTO(
            @PeriodoLetivoValido String periodo,
            @TelefoneBrValido String telefone,
            @DataAnoValido LocalDate data,
            @DataAnoValido LocalDateTime dataHora
    ) {
    }

    @BeforeAll
    static void setup() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    @DisplayName("Deve aceitar períodos válidos AAAA.1 e AAAA.2 e rejeitar formatos inválidos ou períodos fora de 1/2")
    void validarPeriodoLetivo() {
        assertSemViolacoes(new ExemploDTO("2026.1", null, null, null));
        assertSemViolacoes(new ExemploDTO("2026.2", null, null, null));
        assertSemViolacoes(new ExemploDTO(null, null, null, null));

        assertComViolacao(new ExemploDTO("2026.3", null, null, null), "periodo");
        assertComViolacao(new ExemploDTO("2026.0", null, null, null), "periodo");
        assertComViolacao(new ExemploDTO("2026/1", null, null, null), "periodo");
        assertComViolacao(new ExemploDTO("20261", null, null, null), "periodo");
        assertComViolacao(new ExemploDTO("abcd.1", null, null, null), "periodo");
        assertComViolacao(new ExemploDTO("1899.1", null, null, null), "periodo");
        assertComViolacao(new ExemploDTO("2101.2", null, null, null), "periodo");
    }

    @Test
    @DisplayName("Deve aceitar telefones brasileiros válidos (fixo e celular) e rejeitar letras ou DDD/formato inválidos")
    void validarTelefoneBr() {
        assertSemViolacoes(new ExemploDTO(null, "(83) 99999-1111", null, null));
        assertSemViolacoes(new ExemploDTO(null, "(83) 3222-1234", null, null));
        assertSemViolacoes(new ExemploDTO(null, "83999991111", null, null));
        assertSemViolacoes(new ExemploDTO(null, null, null, null));

        assertComViolacao(new ExemploDTO(null, "(83) 9999a-1111", null, null), "telefone");
        assertComViolacao(new ExemploDTO(null, "abc", null, null), "telefone");
        assertComViolacao(new ExemploDTO(null, "(00) 99999-1111", null, null), "telefone");
        assertComViolacao(new ExemploDTO(null, "(83) 89999-1111", null, null), "telefone");
        assertComViolacao(new ExemploDTO(null, "(83) 9999-1111", null, null), "telefone");
        assertComViolacao(new ExemploDTO(null, "(11) 11111-1111", null, null), "telefone");
        assertComViolacao(new ExemploDTO(null, "(83) 9999", null, null), "telefone");
    }

    @Test
    @DisplayName("Deve aceitar datas com ano de 4 dígitos entre 1900 e 2100 e rejeitar anos fora da faixa como 100000")
    void validarAnoData() {
        assertSemViolacoes(new ExemploDTO(null, null, LocalDate.of(2026, 3, 15), LocalDateTime.of(2026, 3, 15, 14, 30)));
        assertSemViolacoes(new ExemploDTO(null, null, LocalDate.of(1900, 1, 1), LocalDateTime.of(2100, 12, 31, 23, 59)));

        assertComViolacao(new ExemploDTO(null, null, LocalDate.of(100000, 1, 1), null), "data");
        assertComViolacao(new ExemploDTO(null, null, LocalDate.of(1899, 12, 31), null), "data");
        assertComViolacao(new ExemploDTO(null, null, LocalDate.of(2101, 1, 1), null), "data");
        assertComViolacao(new ExemploDTO(null, null, null, LocalDateTime.of(100000, 1, 1, 10, 0)), "dataHora");
    }

    private void assertSemViolacoes(ExemploDTO dto) {
        Set<ConstraintViolation<ExemploDTO>> violacoes = validator.validate(dto);
        assertTrue(violacoes.isEmpty(), () -> "Esperava nenhuma violação, mas obteve: " + violacoes);
    }

    private void assertComViolacao(ExemploDTO dto, String campo) {
        Set<ConstraintViolation<ExemploDTO>> violacoes = validator.validate(dto);
        assertFalse(violacoes.isEmpty(), () -> "Esperava violação no campo " + campo);
        assertTrue(
                violacoes.stream().anyMatch(v -> v.getPropertyPath().toString().equals(campo)),
                () -> "Esperava violação no campo " + campo + ", mas obteve: " + violacoes
        );
    }
}
