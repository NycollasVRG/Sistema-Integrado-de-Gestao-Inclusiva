package com.br.CLAI.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CpfUtils - Normalização e validação algorítmica de CPF")
class CpfUtilsTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "52998224725",
            "529.982.247-25",
            "111.444.777-35",
            "22255588846",
            "333.666.999-57",
            "44477700083",
            "555.888.111-94",
            "66699922203"
    })
    @DisplayName("Deve aceitar CPFs válidos com ou sem pontuação")
    void deveAceitarCpfsValidos(String cpf) {
        assertTrue(CpfUtils.isValido(cpf), "Esperava CPF válido: " + cpf);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "123",
            "123456789012",
            "00000000000",
            "111.111.111-11",
            "99999999999",
            "52998224726",
            "52998224715",
            "abc.def.ghi-jk"
    })
    @DisplayName("Deve rejeitar CPFs inválidos, repetidos ou com dígitos verificadores incorretos")
    void deveRejeitarCpfsInvalidos(String cpf) {
        assertFalse(CpfUtils.isValido(cpf), "Esperava CPF inválido: " + cpf);
    }

    @Test
    @DisplayName("Deve normalizar CPF removendo pontuação e retornar null quando vazio")
    void deveNormalizarCpf() {
        assertEquals("52998224725", CpfUtils.normalizar("529.982.247-25"));
        assertEquals("52998224725", CpfUtils.normalizar(" 529 982 247 25 "));
        assertNull(CpfUtils.normalizar(null));
        assertNull(CpfUtils.normalizar("   "));
        assertNull(CpfUtils.normalizar("...---"));
    }
}
