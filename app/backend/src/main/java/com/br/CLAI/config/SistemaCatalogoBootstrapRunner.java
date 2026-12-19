package com.br.CLAI.config;

import com.br.CLAI.domain.Cargo;
import com.br.CLAI.domain.IndicadorReutilizavel;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.repository.CargoRepository;
import com.br.CLAI.repository.IndicadorReutilizavelRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Provisiona de forma idempotente os registros estruturais obrigatórios do sistema em todos os perfis
 * (equivalente aos INSERTs estruturais das antigas migrations V15 e V20):
 * <ul>
 *     <li>5 Cargos estruturais de RBAC ({@code sistema = true});</li>
 *     <li>5 Tags oficiais de deficiência/necessidades específicas ({@link IndicadorReutilizavel}).</li>
 * </ul>
 */
@Component
@Order(2)
public class SistemaCatalogoBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SistemaCatalogoBootstrapRunner.class);

    public static final UUID CARGO_ADMIN_ID = UUID.fromString("11111111-1111-1111-1111-111111111101");
    public static final UUID CARGO_COORDENADOR_ID = UUID.fromString("11111111-1111-1111-1111-111111111102");
    public static final UUID CARGO_PSICOPEDAGOGO_ID = UUID.fromString("11111111-1111-1111-1111-111111111103");
    public static final UUID CARGO_PROFESSOR_ID = UUID.fromString("11111111-1111-1111-1111-111111111104");
    public static final UUID CARGO_ALUNO_APOIADOR_ID = UUID.fromString("11111111-1111-1111-1111-111111111105");

    public static final UUID TAG_VISUAL_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    public static final UUID TAG_AUDITIVA_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    public static final UUID TAG_FISICA_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    public static final UUID TAG_INTELECTUAL_ID = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
    public static final UUID TAG_TEA_ID = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");

    private final CargoRepository cargoRepository;
    private final IndicadorReutilizavelRepository indicadorRepository;

    public SistemaCatalogoBootstrapRunner(
            CargoRepository cargoRepository,
            IndicadorReutilizavelRepository indicadorRepository
    ) {
        this.cargoRepository = cargoRepository;
        this.indicadorRepository = indicadorRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        garantirCargosSistema();
        garantirTagsOficiais();
        log.debug("Catálogo estrutural do sistema (cargos RBAC e tags oficiais) verificado.");
    }

    private void garantirCargosSistema() {
        List<Cargo> cargosPadrao = List.of(
                criarCargo(CARGO_ADMIN_ID, "ADMIN", "Administrador",
                        "Administração geral do sistema, gestão de acessos, auditoria e configurações institucionais.",
                        NivelRestricao.SUPER_RESTRICAO, true),
                criarCargo(CARGO_COORDENADOR_ID, "COORDENADOR", "Coordenador",
                        "Coordenação da CLAI, triagem de indicações, gestão de laudos médicos, planos e cargos.",
                        NivelRestricao.SUPER_RESTRICAO, false),
                criarCargo(CARGO_PSICOPEDAGOGO_ID, "CLAI_PSICOPEDAGOGO", "Psicopedagogo CLAI",
                        "Equipe técnica multidisciplinar da CLAI responsável por estudos de caso, atendimentos e acompanhamento.",
                        NivelRestricao.RESTRICAO_MODERADA, true),
                criarCargo(CARGO_PROFESSOR_ID, "PROFESSOR", "Professor",
                        "Docente responsável por indicações, adaptações DUA, PEI/PEA e relatórios de acompanhamento.",
                        NivelRestricao.ACESSO_FUNCIONAL, false),
                criarCargo(CARGO_ALUNO_APOIADOR_ID, "ALUNO_APOIADOR", "Aluno Apoiador",
                        "Estudante apoiador com acesso funcional restrito aos estudantes acompanhados.",
                        NivelRestricao.ACESSO_FUNCIONAL, false)
        );

        for (Cargo cargo : cargosPadrao) {
            if (!cargoRepository.existsById(cargo.getId())
                    && !cargoRepository.existsByCodigoIgnoreCase(cargo.getCodigo())) {
                cargoRepository.save(cargo);
            }
        }
    }

    private void garantirTagsOficiais() {
        List<IndicadorReutilizavel> tagsPadrao = List.of(
                criarTag(TAG_VISUAL_ID, "Deficiência Visual",
                        "Cegueira ou baixa visão que demanda recursos de acessibilidade visual e tecnologia assistiva."),
                criarTag(TAG_AUDITIVA_ID, "Deficiência Auditiva",
                        "Perda bilateral, parcial ou total da audição, podendo demandar Libras ou recursos visuais."),
                criarTag(TAG_FISICA_ID, "Deficiência Física",
                        "Alteração completa ou parcial de um ou mais segmentos do corpo humano, acarretando comprometimento motor."),
                criarTag(TAG_INTELECTUAL_ID, "Deficiência Intelectual",
                        "Funcionamento intelectual significativamente inferior à média, com limitações adaptativas."),
                criarTag(TAG_TEA_ID, "Transtorno do Espectro Autista (TEA)",
                        "Condição do neurodesenvolvimento caracterizada por desafios na comunicação social e comportamentos repetitivos.")
        );

        for (IndicadorReutilizavel tag : tagsPadrao) {
            if (!indicadorRepository.existsById(tag.getId())
                    && !indicadorRepository.existsByNomeIgnoreCase(tag.getNome())) {
                indicadorRepository.save(tag);
            }
        }
    }

    private Cargo criarCargo(
            UUID id,
            String codigo,
            String nome,
            String descricao,
            NivelRestricao nivel,
            boolean autorizacaoSaude
    ) {
        Cargo cargo = new Cargo(codigo, nome, descricao, nivel, autorizacaoSaude, true, true);
        cargo.setId(id);
        return cargo;
    }

    private IndicadorReutilizavel criarTag(UUID id, String nome, String descricao) {
        IndicadorReutilizavel tag = new IndicadorReutilizavel(nome, descricao);
        tag.setId(id);
        return tag;
    }
}
