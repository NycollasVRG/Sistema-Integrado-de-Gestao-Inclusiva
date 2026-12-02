package com.br.CLAI.handler;

import com.br.CLAI.dto.request.PlanoAcaoRequestDTO;
import jakarta.validation.Valid;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @RestController
    static class StubController {
        @PostMapping("/teste/plano")
        String validarPlano(@Valid @RequestBody PlanoAcaoRequestDTO dto) {
            return "ok";
        }

        @GetMapping("/teste/auditoria")
        String filtrarAuditoria(@RequestParam UUID usuarioId) {
            return usuarioId.toString();
        }

        @PostMapping("/teste/login-erro")
        String erroLogin() {
            throw new BadCredentialsException("senha errada para admin");
        }
    }

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(new StubController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("Deve retornar mensagens específicas por campo e rótulos amigáveis em erro de validação")
    void deveRetornarErroEspecificoPorCampo() throws Exception {
        String payload = """
                {
                  "acompanhamentoId": "11111111-1111-1111-1111-111111111111",
                  "periodoLetivo": "2026.3",
                  "telefoneEstudante": "abc123",
                  "dataNascimento": "1800-01-01"
                }
                """;

        mockMvc.perform(post("/teste/plano")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.periodoLetivo").exists())
                .andExpect(jsonPath("$.errors.telefoneEstudante").exists())
                .andExpect(jsonPath("$.errors.dataNascimento").exists())
                .andExpect(jsonPath("$.detail", containsString("Período letivo:")))
                .andExpect(jsonPath("$.detail", containsString("Telefone do estudante:")))
                .andExpect(jsonPath("$.detail", containsString("Data de nascimento:")));
    }

    @Test
    @DisplayName("Deve apontar o campo mal formatado quando uma data em JSON não pode ser desserializada")
    void deveApontarCampoEmDataMalFormatadaNoJson() throws Exception {
        String payload = """
                {
                  "acompanhamentoId": "11111111-1111-1111-1111-111111111111",
                  "dataNascimento": "31/02/2026"
                }
                """;

        mockMvc.perform(post("/teste/plano")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.dataNascimento").exists())
                .andExpect(jsonPath("$.detail", containsString("Data de nascimento:")));
    }

    @Test
    @DisplayName("Deve retornar mensagem amigável para parâmetro UUID mal formatado")
    void deveRetornarMensagemAmigavelParaParametroInvalido() throws Exception {
        mockMvc.perform(get("/teste/auditoria").param("usuarioId", "nao-eh-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.usuarioId").exists())
                .andExpect(jsonPath("$.detail", containsString("ID do usuário:")));
    }

    @Test
    @DisplayName("Deve manter mensagem genérica de segurança em falha de autenticação")
    void deveManterMensagemGenericaEmFalhaDeAutenticacao() throws Exception {
        mockMvc.perform(post("/teste/login-erro"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Credenciais inválidas: username ou senha incorretos."))
                .andExpect(jsonPath("$.detail", not(containsString("admin"))));
    }
}
