package com.br.CLAI.persistence;

import com.br.CLAI.repository.UsuarioRepository;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("dev")
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Integração Flyway + Hibernate ddl-auto: validate em PostgreSQL 16")
class FlywaySchemaValidationIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    @DisplayName("Perfil dev: Flyway aplica V1 a V19 e seeds R__01..04 e Hibernate validate passa")
    void deveExecutarMigrationsESeedsDevEValidarSchemaJpa() {
        List<String> scriptsAplicados = Arrays.stream(flyway.info().applied())
                .map(MigrationInfo::getScript)
                .filter(script -> script != null && script.endsWith(".sql"))
                .toList();

        assertEquals(List.of(
                "V1__create_initial_schema.sql",
                "V2__constraints_indexes_and_comments.sql",
                "V3__alinhamento_anexo_iii_pei_pea.sql",
                "V4__evolucao_estudo_caso_versionamento_e_historico.sql",
                "V5__evolucao_plano_acao_anexo_iii.sql",
                "V6__create_rai_and_notificacao.sql",
                "V7__create_atendimento.sql",
                "V8__adicionar_foto_url_aluno.sql",
                "V9__create_anexo_role_permitida.sql",
                "V10__create_indicacao.sql",
                "V11__create_ata_reuniao.sql",
                "V12__create_audit_log.sql",
                "V13__create_alerta_pedagogico.sql",
                "V14__alinhamento_anexos_oficiais_clai.sql",
                "V15__create_cargo.sql",
                "V16__create_vinculo_estudante_profissional.sql",
                "V17__hardening_constraints_indexes_audit_and_pei_permissoes.sql",
                "V18__adicionar_sistema_usuario.sql",
                "V19__renomear_email_para_username.sql",
                "R__01_seed_us11_rbac.sql",
                "R__02_seed_us02_estudo_caso.sql",
                "R__03_seed_us03_planejamento_pedagogico.sql",
                "R__04_seed_vinculos_estudantes.sql"
        ), scriptsAplicados);

        Integer totalTabelasSigi = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'sigi' AND table_type = 'BASE TABLE'",
                Integer.class
        );
        assertEquals(28, totalTabelasSigi,
                "27 tabelas de domínio (incluindo pei_anexo_role_permitida, audit_log, alerta_pedagogico, rai_habilidade, cargo e vinculo_estudante_profissional) + flyway_schema_history no schema sigi.");

        Integer indiceEstudoAtivo = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pg_indexes WHERE schemaname = 'sigi' AND indexname = 'idx_estudo_caso_ativo'",
                Integer.class
        );
        assertEquals(1, indiceEstudoAtivo);

        assertEquals(5, usuarioRepository.count(), "Os 5 usuários base RBAC devem ser semeados em dev.");
        assertTrue(usuarioRepository.findByUsername("administrador.do.sistema.admin").isPresent());
        assertTrue(usuarioRepository.findByUsername("aluno.apoiador.teste.aluno_apoiador").isPresent());
        assertTrue(usuarioRepository.findByUsername("coordenador.geral.clai.coordenador").isPresent());
        assertTrue(usuarioRepository.findByUsername("psicopedagoga.medica.especialista.clai_psicopedagogo").isPresent());
        assertTrue(usuarioRepository.findByUsername("professor.titular.professor").isPresent());
    }

    @Test
    @DisplayName("Perfil prd: Flyway aplica apenas db/migration (V1 a V19) sem inserir dados fictícios")
    void deveExecutarApenasMigrationsEstruturaisSemSeedsParaPrd() throws Exception {
        String baseUrl = postgres.getJdbcUrl();
        try (Connection conn = DriverManager.getConnection(baseUrl, postgres.getUsername(), postgres.getPassword());
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE DATABASE sigi_prd_check");
        }

        String prdUrl = baseUrl.replace("/" + postgres.getDatabaseName(), "/sigi_prd_check");
        Flyway prdFlyway = Flyway.configure()
                .dataSource(prdUrl, postgres.getUsername(), postgres.getPassword())
                .schemas("sigi")
                .defaultSchema("sigi")
                .locations("classpath:db/migration")
                .load();

        prdFlyway.migrate();

        List<String> scriptsPrd = Arrays.stream(prdFlyway.info().applied())
                .map(MigrationInfo::getScript)
                .filter(script -> script != null && script.endsWith(".sql"))
                .toList();

        assertEquals(List.of(
                "V1__create_initial_schema.sql",
                "V2__constraints_indexes_and_comments.sql",
                "V3__alinhamento_anexo_iii_pei_pea.sql",
                "V4__evolucao_estudo_caso_versionamento_e_historico.sql",
                "V5__evolucao_plano_acao_anexo_iii.sql",
                "V6__create_rai_and_notificacao.sql",
                "V7__create_atendimento.sql",
                "V8__adicionar_foto_url_aluno.sql",
                "V9__create_anexo_role_permitida.sql",
                "V10__create_indicacao.sql",
                "V11__create_ata_reuniao.sql",
                "V12__create_audit_log.sql",
                "V13__create_alerta_pedagogico.sql",
                "V14__alinhamento_anexos_oficiais_clai.sql",
                "V15__create_cargo.sql",
                "V16__create_vinculo_estudante_profissional.sql",
                "V17__hardening_constraints_indexes_audit_and_pei_permissoes.sql",
                "V18__adicionar_sistema_usuario.sql",
                "V19__renomear_email_para_username.sql"
        ), scriptsPrd);

        try (Connection prdConn = DriverManager.getConnection(prdUrl, postgres.getUsername(), postgres.getPassword());
             Statement stmt = prdConn.createStatement();
             var rs = stmt.executeQuery("SELECT COUNT(*) FROM sigi.usuario")) {
            assertTrue(rs.next());
            assertEquals(0, rs.getInt(1), "Banco de produção não deve conter usuários de teste.");
        }
    }
}
