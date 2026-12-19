package com.br.CLAI.config;

import com.br.CLAI.domain.Acompanhamento;
import com.br.CLAI.domain.Aluno;
import com.br.CLAI.domain.Cargo;
import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.VinculoEstudanteProfissional;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.domain.enums.StatusAluno;
import com.br.CLAI.repository.AcompanhamentoRepository;
import com.br.CLAI.repository.AlunoRepository;
import com.br.CLAI.repository.CargoRepository;
import com.br.CLAI.repository.UsuarioRepository;
import com.br.CLAI.repository.VinculoEstudanteProfissionalRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Seeds idempotentes exclusivos do perfil {@code dev} (substituem R__01 a R__04 do Flyway).
 * Mantém os mesmos UUIDs fixos e credenciais ("senha123") para compatibilidade com as coleções Postman.
 */
@Component
@Profile("dev")
@Order(5)
public class DevSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevSeedRunner.class);

    private static final String BCRYPT_SENHA123 =
            "$2a$10$P.HQ81At.XE1IE7ekR9tDOqLhit.7kAiWoqOgFRI2J2t0K6QksLeC";

    private static final UUID USER_ADMIN_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID USER_APOIADOR_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID USER_COORD_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    private static final UUID USER_PSICO_ID = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
    private static final UUID USER_PROF_ID = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");

    private static final UUID ALUNO_1_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID ALUNO_2_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private static final UUID ACOMP_1_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID ACOMP_2_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");

    private static final UUID VINCULO_1_ID = UUID.fromString("44444444-4444-4444-4444-444444444401");
    private static final UUID VINCULO_2_ID = UUID.fromString("44444444-4444-4444-4444-444444444402");

    private final UsuarioRepository usuarioRepository;
    private final AlunoRepository alunoRepository;
    private final AcompanhamentoRepository acompanhamentoRepository;
    private final CargoRepository cargoRepository;
    private final VinculoEstudanteProfissionalRepository vinculoRepository;

    public DevSeedRunner(
            UsuarioRepository usuarioRepository,
            AlunoRepository alunoRepository,
            AcompanhamentoRepository acompanhamentoRepository,
            CargoRepository cargoRepository,
            VinculoEstudanteProfissionalRepository vinculoRepository
    ) {
        this.usuarioRepository = usuarioRepository;
        this.alunoRepository = alunoRepository;
        this.acompanhamentoRepository = acompanhamentoRepository;
        this.cargoRepository = cargoRepository;
        this.vinculoRepository = vinculoRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        semearUsuarios();
        semearAlunosEAcompanhamentos();
        semearVinculos();
        log.info("Seeds de desenvolvimento (dev) verificados/aplicados no MongoDB.");
    }

    private void semearUsuarios() {
        List<Usuario> usuarios = List.of(
                criarUsuario(USER_ADMIN_ID, "Administrador do Sistema", "administrador.do.sistema.admin",
                        "52998224725", Role.ADMIN, NivelRestricao.SUPER_RESTRICAO, true),
                criarUsuario(USER_APOIADOR_ID, "Aluno Apoiador Teste", "aluno.apoiador.teste.aluno_apoiador",
                        "11144477735", Role.ALUNO_APOIADOR, NivelRestricao.ACESSO_FUNCIONAL, false),
                criarUsuario(USER_COORD_ID, "Coordenador Geral CLAI", "coordenador.geral.clai.coordenador",
                        "22255588846", Role.COORDENADOR, NivelRestricao.SUPER_RESTRICAO, false),
                criarUsuario(USER_PSICO_ID, "Psicopedagoga Médica Especialista",
                        "psicopedagoga.medica.especialista.clai_psicopedagogo",
                        "33366699957", Role.CLAI_PSICOPEDAGOGO, NivelRestricao.RESTRICAO_MODERADA, true),
                criarUsuario(USER_PROF_ID, "Professor Titular", "professor.titular.professor",
                        "44477700083", Role.PROFESSOR, NivelRestricao.ACESSO_FUNCIONAL, false)
        );
        for (Usuario u : usuarios) {
            if (!usuarioRepository.existsById(u.getId()) && !usuarioRepository.existsByUsernameIgnoreCase(u.getUsername())) {
                usuarioRepository.save(u);
            }
        }
    }

    private void semearAlunosEAcompanhamentos() {
        Aluno aluno1 = alunoRepository.findById(ALUNO_1_ID)
                .or(() -> alunoRepository.findByMatricula("MAT-TEST-001"))
                .orElseGet(() -> {
                    Aluno a = new Aluno("Aluno Teste Fluxo Completo", "MAT-TEST-001");
                    a.setId(ALUNO_1_ID);
                    a.setCpf("55588811194");
                    a.setCurso("Tecnologia em Sistemas para Internet");
                    a.setTurma("P4");
                    a.setStatus(StatusAluno.ATIVO);
                    a.setAtivo(true);
                    return alunoRepository.save(a);
                });

        Aluno aluno2 = alunoRepository.findById(ALUNO_2_ID)
                .or(() -> alunoRepository.findByMatricula("MAT-TEST-002"))
                .orElseGet(() -> {
                    Aluno a = new Aluno("Aluno Teste Conflito Ativo", "MAT-TEST-002");
                    a.setId(ALUNO_2_ID);
                    a.setCpf("66699922203");
                    a.setCurso("Engenharia Elétrica");
                    a.setTurma("P2");
                    a.setStatus(StatusAluno.ATIVO);
                    a.setAtivo(true);
                    return alunoRepository.save(a);
                });

        if (!acompanhamentoRepository.existsById(ACOMP_1_ID)
                && acompanhamentoRepository.findByAlunoId(aluno1.getId()).isEmpty()) {
            Acompanhamento ac1 = new Acompanhamento(aluno1, LocalDate.of(2026, 2, 1));
            ac1.setId(ACOMP_1_ID);
            acompanhamentoRepository.save(ac1);
        }

        if (!acompanhamentoRepository.existsById(ACOMP_2_ID)
                && acompanhamentoRepository.findByAlunoId(aluno2.getId()).isEmpty()) {
            Acompanhamento ac2 = new Acompanhamento(aluno2, LocalDate.of(2026, 2, 1));
            ac2.setId(ACOMP_2_ID);
            acompanhamentoRepository.save(ac2);
        }
    }

    private void semearVinculos() {
        Aluno aluno1 = alunoRepository.findById(ALUNO_1_ID).orElse(null);
        Usuario prof = usuarioRepository.findById(USER_PROF_ID).orElse(null);
        Usuario apoiador = usuarioRepository.findById(USER_APOIADOR_ID).orElse(null);
        Cargo cargoProf = cargoRepository.findById(SistemaCatalogoBootstrapRunner.CARGO_PROFESSOR_ID).orElse(null);
        Cargo cargoApoiador = cargoRepository.findById(SistemaCatalogoBootstrapRunner.CARGO_ALUNO_APOIADOR_ID).orElse(null);

        if (aluno1 != null && prof != null
                && !vinculoRepository.existsById(VINCULO_1_ID)
                && !vinculoRepository.existsByUsuarioIdAndAlunoId(prof.getId(), aluno1.getId())) {
            VinculoEstudanteProfissional v1 = new VinculoEstudanteProfissional(
                    prof, aluno1, cargoProf, "Professor responsável pelo acompanhamento pedagógico em sala."
            );
            v1.setId(VINCULO_1_ID);
            v1.setCriadoPor(USER_COORD_ID);
            v1.setAtualizadoPor(USER_COORD_ID);
            vinculoRepository.save(v1);
        }

        if (aluno1 != null && apoiador != null
                && !vinculoRepository.existsById(VINCULO_2_ID)
                && !vinculoRepository.existsByUsuarioIdAndAlunoId(apoiador.getId(), aluno1.getId())) {
            VinculoEstudanteProfissional v2 = new VinculoEstudanteProfissional(
                    apoiador, aluno1, cargoApoiador, "Aluno apoiador vinculado para mediação nas atividades acadêmicas."
            );
            v2.setId(VINCULO_2_ID);
            v2.setCriadoPor(USER_COORD_ID);
            v2.setAtualizadoPor(USER_COORD_ID);
            vinculoRepository.save(v2);
        }
    }

    private Usuario criarUsuario(
            UUID id,
            String nome,
            String username,
            String cpf,
            Role role,
            NivelRestricao nivel,
            boolean autorizacaoSaude
    ) {
        Usuario u = new Usuario(nome, username, BCRYPT_SENHA123, role, nivel, autorizacaoSaude);
        u.setId(id);
        u.setCpf(cpf);
        u.setAcessoAtivo(true);
        u.setTokenVersion(1);
        u.setSistema(true);
        return u;
    }
}
