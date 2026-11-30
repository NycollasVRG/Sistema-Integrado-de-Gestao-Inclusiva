package com.br.CLAI.controller;

import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.repository.UsuarioRepository;
import com.br.CLAI.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Contrato de Integração: OpenAPI, Mapa errors RFC 9457 e CORS")
class IntegracaoContratoOpenApiTest {

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private UsuarioRepository usuarioRepository;

    private MockMvc mockMvc;
    private String tokenCoordenador;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Usuario usuario = new Usuario(
                "Coord Contrato",
                "coord.contrato." + sufixo + "@sigi.ifpb.edu.br",
                "hash",
                Role.COORDENADOR,
                NivelRestricao.SUPER_RESTRICAO,
                true
        );
        usuario.setAcessoAtivo(true);
        usuario.setTokenVersion(1);
        usuario = usuarioRepository.saveAndFlush(usuario);
        tokenCoordenador = jwtService.gerarToken(usuario);
    }

    @Test
    @DisplayName("GET /v3/api-docs expõe especificação OpenAPI 3 com os endpoints da API")
    void deveExporDocumentacaoOpenApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.paths['/api/cargos']").exists())
                .andExpect(jsonPath("$.paths['/api/usuarios']").exists())
                .andExpect(jsonPath("$.paths['/api/notificacoes/minhas']").exists())
                .andExpect(jsonPath("$.paths['/api/peis/{id}/permissoes-anexos']").exists());
    }

    @Test
    @DisplayName("Erro de validação @Valid retorna ProblemDetail 400 com mapa errors por campo")
    void erroValidacaoDeveRetornarMapaErrors() throws Exception {
        mockMvc.perform(post("/api/cargos")
                        .header("Authorization", "Bearer " + tokenCoordenador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"\",\"nome\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.type").value("https://api.sigi.com/errors/validacao"))
                .andExpect(jsonPath("$.errors.codigo").exists())
                .andExpect(jsonPath("$.errors.nome").exists());
    }

    @Test
    @DisplayName("Preflight CORS expõe Content-Disposition e Retry-After")
    void corsDeveExporHeadersNecessarios() throws Exception {
        mockMvc.perform(options("/api/alunos/" + UUID.randomUUID() + "/dossie/exportar")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Expose-Headers", containsString("Content-Disposition")))
                .andExpect(header().string("Access-Control-Expose-Headers", containsString("Retry-After")));
    }
}
