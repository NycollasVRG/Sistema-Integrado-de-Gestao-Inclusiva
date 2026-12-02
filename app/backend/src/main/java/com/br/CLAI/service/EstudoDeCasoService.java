package com.br.CLAI.service;

import com.br.CLAI.domain.Aluno;
import com.br.CLAI.domain.EstudoDeCaso;
import com.br.CLAI.domain.Indicacao;
import com.br.CLAI.domain.IndicadorReutilizavel;
import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.StatusEstudoCaso;
import com.br.CLAI.dto.request.EstudoDeCasoRequestDTO;
import com.br.CLAI.dto.request.EstudoDeCasoUpdateDTO;
import com.br.CLAI.dto.response.EstudoDeCasoResponseDTO;
import com.br.CLAI.exception.NaoEncontradoException;
import com.br.CLAI.exception.RegraDeNegocioException;
import com.br.CLAI.mapper.EstudoDeCasoMapper;
import com.br.CLAI.repository.AlunoRepository;
import com.br.CLAI.repository.EstudoDeCasoRepository;
import com.br.CLAI.repository.IndicacaoRepository;
import com.br.CLAI.repository.IndicadorReutilizavelRepository;
import com.br.CLAI.repository.UsuarioRepository;
import com.br.CLAI.service.validator.EstudoDeCasoValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class EstudoDeCasoService {

    private final EstudoDeCasoRepository repository;
    private final AlunoRepository alunoRepository;
    private final IndicadorReutilizavelRepository indicadorRepository;
    private final EstudoDeCasoValidator validator;
    private final EstudoDeCasoMapper mapper;
    private final AcessoEstudanteService acessoEstudanteService;
    private final IndicacaoRepository indicacaoRepository;
    private final UsuarioRepository usuarioRepository;

    public EstudoDeCasoService(EstudoDeCasoRepository repository,
                               AlunoRepository alunoRepository,
                               IndicadorReutilizavelRepository indicadorRepository,
                               EstudoDeCasoValidator validator,
                               EstudoDeCasoMapper mapper) {
        this(repository, alunoRepository, indicadorRepository, validator, mapper, null, null, null);
    }

    public EstudoDeCasoService(EstudoDeCasoRepository repository,
                               AlunoRepository alunoRepository,
                               IndicadorReutilizavelRepository indicadorRepository,
                               EstudoDeCasoValidator validator,
                               EstudoDeCasoMapper mapper,
                               AcessoEstudanteService acessoEstudanteService) {
        this(repository, alunoRepository, indicadorRepository, validator, mapper, acessoEstudanteService, null, null);
    }

    @Autowired
    public EstudoDeCasoService(EstudoDeCasoRepository repository,
                               AlunoRepository alunoRepository,
                               IndicadorReutilizavelRepository indicadorRepository,
                               EstudoDeCasoValidator validator,
                               EstudoDeCasoMapper mapper,
                               AcessoEstudanteService acessoEstudanteService,
                               IndicacaoRepository indicacaoRepository,
                               UsuarioRepository usuarioRepository) {
        this.repository = repository;
        this.alunoRepository = alunoRepository;
        this.indicadorRepository = indicadorRepository;
        this.validator = validator;
        this.mapper = mapper;
        this.acessoEstudanteService = acessoEstudanteService;
        this.indicacaoRepository = indicacaoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public EstudoDeCasoResponseDTO criar(EstudoDeCasoRequestDTO dto, UUID usuarioId) {
        validarUsuarioResponsavel(usuarioId);
        validarAcessoAoEstudante(dto.alunoId());

        // Validação TA2.3
        validator.validarConclusao(dto);

        Aluno aluno = alunoRepository.findById(dto.alunoId())
                .orElseThrow(() -> new RegraDeNegocioException("Aluno não encontrado."));

        List<IndicadorReutilizavel> indicadores = buscarEValidarIndicadores(dto.indicadoresIds());
        List<EstudoDeCaso> estudosExistentes = repository.findByAlunoId(dto.alunoId());

        if (StatusEstudoCaso.RASCUNHO.equals(dto.status()) && possuiRascunhoAberto(estudosExistentes)) {
            throw new RegraDeNegocioException(
                    "Já existe um Estudo de Caso em rascunho para este estudante. Continue a edição ou descarte o rascunho atual antes de iniciar outro."
            );
        }

        EstudoDeCaso entidade = mapper.toEntity(dto, aluno, indicadores);
        if (StatusEstudoCaso.RASCUNHO.equals(dto.status())) {
            aplicarVersionamento(entidade, estudosExistentes);
        } else {
            aplicarVersionamentoEEncerrarAtivoAnterior(entidade, estudosExistentes, usuarioId);
        }
        entidade.setCriadoPor(usuarioId);
        entidade.setAtualizadoPor(usuarioId);

        EstudoDeCaso salvo = repository.save(entidade);
        return mapper.toResponse(salvo, resolverNomeUsuario(salvo.getAtualizadoPor()));
    }

    /**
     * Inicia um Estudo de Caso em {@link StatusEstudoCaso#RASCUNHO} a partir da aprovação de uma indicação
     * de demanda espontânea (US 10 / TA10.3), preservando eventual estudo ATIVO pré-existente até que o
     * novo estudo seja efetivamente concluído/ativado pela equipe CLAI.
     * Caso já exista um rascunho aberto para o estudante, reaproveita-o para evitar duplicidade.
     */
    @Transactional
    public EstudoDeCaso iniciarRascunhoPorIndicacao(Aluno aluno, String diagnosticoInicial, UUID usuarioId) {
        validarUsuarioResponsavel(usuarioId);
        if (aluno == null || aluno.getId() == null) {
            throw new RegraDeNegocioException("Estudante inválido para iniciar o Estudo de Caso.");
        }

        List<EstudoDeCaso> estudosExistentes = repository.findByAlunoId(aluno.getId());
        EstudoDeCaso rascunhoExistente = encontrarRascunhoAberto(estudosExistentes);
        if (rascunhoExistente != null) {
            if ((rascunhoExistente.getDiagnosticoInicial() == null || rascunhoExistente.getDiagnosticoInicial().isBlank())
                    && diagnosticoInicial != null && !diagnosticoInicial.isBlank()) {
                rascunhoExistente.setDiagnosticoInicial(diagnosticoInicial);
                rascunhoExistente.setAtualizadoPor(usuarioId);
                return repository.save(rascunhoExistente);
            }
            return rascunhoExistente;
        }

        EstudoDeCaso rascunho = new EstudoDeCaso(aluno, StatusEstudoCaso.RASCUNHO, diagnosticoInicial);
        aplicarVersionamento(rascunho, estudosExistentes);
        rascunho.setCriadoPor(usuarioId);
        rascunho.setAtualizadoPor(usuarioId);

        return repository.save(rascunho);
    }

    private void aplicarVersionamentoEEncerrarAtivoAnterior(
            EstudoDeCaso novoEstudo,
            List<EstudoDeCaso> estudosExistentes,
            UUID usuarioId) {

        if (estudosExistentes == null || estudosExistentes.isEmpty()) {
            novoEstudo.setVersao(1);
            novoEstudo.setEstudoOrigem(null);
            return;
        }

        // TA2.4: Garante apenas 1 Estudo ATIVO simultâneo por aluno encerrando o ativo anterior
        if (StatusEstudoCaso.ATIVO.equals(novoEstudo.getStatus())) {
            for (EstudoDeCaso existente : estudosExistentes) {
                if (StatusEstudoCaso.ATIVO.equals(existente.getStatus())) {
                    existente.setStatus(StatusEstudoCaso.ENCERRADO);
                    existente.setAtualizadoEm(LocalDateTime.now());
                    existente.setAtualizadoPor(usuarioId);
                    repository.saveAndFlush(existente);
                }
            }
        }

        aplicarVersionamento(novoEstudo, estudosExistentes);
    }

    private void aplicarVersionamento(EstudoDeCaso novoEstudo, List<EstudoDeCaso> estudosExistentes) {
        if (estudosExistentes == null || estudosExistentes.isEmpty()) {
            novoEstudo.setVersao(1);
            novoEstudo.setEstudoOrigem(null);
            return;
        }

        int maiorVersao = estudosExistentes.stream()
                .map(EstudoDeCaso::getVersao)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .max()
                .orElse(1);

        novoEstudo.setVersao(Math.max(maiorVersao, 1) + 1);
        novoEstudo.setEstudoOrigem(resolverEstudoOrigem(estudosExistentes));
    }

    private EstudoDeCaso resolverEstudoOrigem(List<EstudoDeCaso> estudosExistentes) {
        EstudoDeCaso candidato = estudosExistentes.stream()
                .min(Comparator
                        .comparing((EstudoDeCaso e) -> e.getEstudoOrigem() == null ? 0 : 1)
                        .thenComparingInt(e -> e.getVersao() != null ? e.getVersao() : Integer.MAX_VALUE)
                        .thenComparing(EstudoDeCaso::getCriadoEm, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(EstudoDeCaso::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);

        if (candidato == null) {
            return null;
        }
        return candidato.getEstudoOrigem() != null ? candidato.getEstudoOrigem() : candidato;
    }

    @Transactional(readOnly = true)
    public EstudoDeCasoResponseDTO buscarPorId(UUID id) {
        EstudoDeCaso estudo = repository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Estudo de Caso não encontrado com o ID fornecido."));
        if (estudo.getAluno() != null) {
            validarAcessoAoEstudante(estudo.getAluno().getId());
        }
        return mapper.toResponse(estudo, resolverNomeUsuario(estudo.getAtualizadoPor()));
    }

    @Transactional(readOnly = true)
    public List<EstudoDeCasoResponseDTO> listarPorAluno(UUID alunoId) {
        validarAcessoAoEstudante(alunoId);
        if (!alunoRepository.existsById(alunoId)) {
            throw new NaoEncontradoException("Aluno não encontrado com o ID fornecido.");
        }
        List<EstudoDeCaso> estudos = OrdenacaoAuditoria.ordenarEstudosPorVigencia(repository.findByAlunoId(alunoId));
        Map<UUID, String> nomesPorId = resolverNomesUsuariosEmLote(estudos);
        return estudos.stream()
                .map(e -> mapper.toResponse(e, nomesPorId.get(e.getAtualizadoPor())))
                .toList();
    }

    /**
     * Atualiza apenas Estudos de Caso em RASCUNHO.
     * Estudos concluídos (ATIVO ou ENCERRADO) são estritamente imutáveis quanto ao conteúdo (TA2.1 / TA2.4);
     * para evoluí-los deve-se usar {@link #reabrir(UUID, UUID)}, que gera uma nova versão em RASCUNHO.
     */
    @Transactional
    public EstudoDeCasoResponseDTO atualizar(UUID id, EstudoDeCasoUpdateDTO dto, UUID usuarioId) {
        validarUsuarioResponsavel(usuarioId);

        EstudoDeCaso estudo = repository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Estudo de Caso não encontrado com o ID fornecido."));
        if (estudo.getAluno() != null) {
            validarAcessoAoEstudante(estudo.getAluno().getId());
        }

        if (StatusEstudoCaso.ENCERRADO.equals(estudo.getStatus())
                || StatusEstudoCaso.ATIVO.equals(estudo.getStatus())) {
            throw new RegraDeNegocioException(
                    "Estudos de Caso concluídos são imutáveis. Utilize a reabertura para gerar uma nova versão em rascunho."
            );
        }

        // Validação TA2.3
        validator.validarConclusao(dto);

        // Validação TA2.4: Se estiver concluindo como ATIVO, encerra eventual ATIVO anterior ou bloqueia se indicado
        if (StatusEstudoCaso.ATIVO.equals(dto.status())
                && estudo.getAluno() != null
                && repository.existsByAlunoIdAndStatusAndIdNot(estudo.getAluno().getId(), StatusEstudoCaso.ATIVO, id)) {
            List<EstudoDeCaso> doAluno = repository.findByAlunoId(estudo.getAluno().getId());
            for (EstudoDeCaso existente : doAluno) {
                if (!id.equals(existente.getId()) && StatusEstudoCaso.ATIVO.equals(existente.getStatus())) {
                    existente.setStatus(StatusEstudoCaso.ENCERRADO);
                    existente.setAtualizadoEm(LocalDateTime.now());
                    existente.setAtualizadoPor(usuarioId);
                    repository.saveAndFlush(existente);
                }
            }
        }

        List<IndicadorReutilizavel> novosIndicadores = null;
        if (dto.indicadoresIds() != null) {
            novosIndicadores = buscarEValidarIndicadores(dto.indicadoresIds());
        }

        mapper.updateEntityFromDto(estudo, dto, novosIndicadores);
        estudo.setAtualizadoPor(usuarioId);

        EstudoDeCaso salvo = repository.save(estudo);
        return mapper.toResponse(salvo, resolverNomeUsuario(salvo.getAtualizadoPor()));
    }

    /**
     * Reabre um Estudo de Caso concluído (ATIVO ou ENCERRADO) preservando-o intacto e imutável
     * no histórico e gerando uma nova versão em {@link StatusEstudoCaso#RASCUNHO} (versao + 1).
     */
    @Transactional
    public EstudoDeCasoResponseDTO reabrir(UUID id, UUID usuarioId) {
        validarUsuarioResponsavel(usuarioId);

        EstudoDeCaso estudoBase = repository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Estudo de Caso não encontrado com o ID fornecido."));
        if (estudoBase.getAluno() != null) {
            validarAcessoAoEstudante(estudoBase.getAluno().getId());
        }

        if (StatusEstudoCaso.RASCUNHO.equals(estudoBase.getStatus())) {
            throw new RegraDeNegocioException("O Estudo de Caso já se encontra em status de Rascunho.");
        }

        List<EstudoDeCaso> estudosExistentes = estudoBase.getAluno() != null
                ? repository.findByAlunoId(estudoBase.getAluno().getId())
                : List.of(estudoBase);

        if (possuiRascunhoAberto(estudosExistentes)) {
            throw new RegraDeNegocioException(
                    "Já existe uma versão em rascunho aberta para este estudante. Conclua ou descarte o rascunho atual antes de reabrir outra versão."
            );
        }

        EstudoDeCaso novaVersao = new EstudoDeCaso();
        novaVersao.setAluno(estudoBase.getAluno());
        novaVersao.setStatus(StatusEstudoCaso.RASCUNHO);
        novaVersao.setDiagnosticoInicial(estudoBase.getDiagnosticoInicial());
        novaVersao.setHistorico(estudoBase.getHistorico());
        novaVersao.setHistoricoFamiliar(estudoBase.getHistoricoFamiliar());
        novaVersao.setHistoricoSocioemocional(estudoBase.getHistoricoSocioemocional());
        if (estudoBase.getIndicadores() != null) {
            novaVersao.setIndicadores(new ArrayList<>(estudoBase.getIndicadores()));
        }

        aplicarVersionamento(novaVersao, estudosExistentes);
        if (novaVersao.getEstudoOrigem() == null) {
            novaVersao.setEstudoOrigem(estudoBase.getEstudoOrigem() != null ? estudoBase.getEstudoOrigem() : estudoBase);
        }
        novaVersao.setCriadoPor(usuarioId);
        novaVersao.setAtualizadoPor(usuarioId);

        EstudoDeCaso salvo = repository.save(novaVersao);
        return mapper.toResponse(salvo, resolverNomeUsuario(salvo.getAtualizadoPor()));
    }

    /**
     * Exclui logicamente (soft delete) um Estudo de Caso — tanto em RASCUNHO quanto concluído (ATIVO/ENCERRADO) —
     * desfazendo referências de {@code Indicacao.estudoDeCaso} e {@code EstudoDeCaso.estudoOrigem} antes do
     * {@code @SoftDelete} para evitar {@code EntityNotFoundException} em leituras subsequentes.
     */
    @Transactional
    public void excluir(UUID id, UUID usuarioId) {
        validarUsuarioResponsavel(usuarioId);

        EstudoDeCaso estudo = repository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Estudo de Caso não encontrado com o ID fornecido."));
        if (estudo.getAluno() != null) {
            validarAcessoAoEstudante(estudo.getAluno().getId());
        }

        if (indicacaoRepository != null) {
            List<Indicacao> indicacoesVinculadas = indicacaoRepository.findByEstudoDeCasoId(id);
            if (indicacoesVinculadas != null && !indicacoesVinculadas.isEmpty()) {
                for (Indicacao indicacao : indicacoesVinculadas) {
                    indicacao.setEstudoDeCaso(null);
                    indicacaoRepository.save(indicacao);
                }
                indicacaoRepository.flush();
            }
        }

        List<EstudoDeCaso> derivados = repository.findByEstudoOrigemId(id);
        if (derivados != null && !derivados.isEmpty()) {
            EstudoDeCaso novaRaiz = estudo.getEstudoOrigem();
            for (EstudoDeCaso derivado : derivados) {
                if (!id.equals(derivado.getId())) {
                    derivado.setEstudoOrigem(novaRaiz);
                    repository.save(derivado);
                }
            }
            repository.flush();
        }

        estudo.setAtualizadoPor(usuarioId);
        repository.save(estudo);

        repository.delete(estudo);
        repository.flush();
    }

    private boolean possuiRascunhoAberto(List<EstudoDeCaso> estudos) {
        return encontrarRascunhoAberto(estudos) != null;
    }

    private EstudoDeCaso encontrarRascunhoAberto(List<EstudoDeCaso> estudos) {
        if (estudos == null || estudos.isEmpty()) {
            return null;
        }
        return estudos.stream()
                .filter(e -> StatusEstudoCaso.RASCUNHO.equals(e.getStatus()))
                .max(Comparator
                        .comparing((EstudoDeCaso e) -> e.getVersao() != null ? e.getVersao() : 0)
                        .thenComparing(EstudoDeCaso::getAtualizadoEm, Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);
    }

    private String resolverNomeUsuario(UUID usuarioId) {
        if (usuarioId == null || usuarioRepository == null) {
            return null;
        }
        return usuarioRepository.findById(usuarioId)
                .map(Usuario::getNome)
                .orElse(null);
    }

    private Map<UUID, String> resolverNomesUsuariosEmLote(List<EstudoDeCaso> estudos) {
        if (usuarioRepository == null || estudos == null || estudos.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<UUID> ids = new LinkedHashSet<>();
        for (EstudoDeCaso e : estudos) {
            if (e.getAtualizadoPor() != null) {
                ids.add(e.getAtualizadoPor());
            }
        }
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<UUID, String> nomes = new HashMap<>();
        for (Usuario u : usuarioRepository.findAllById(ids)) {
            if (u.getId() != null) {
                nomes.put(u.getId(), u.getNome());
            }
        }
        return nomes;
    }

    private void validarUsuarioResponsavel(UUID usuarioId) {
        if (usuarioId == null) {
            throw new AuthenticationCredentialsNotFoundException(
                    "Autenticação obrigatória para acessar este recurso."
            );
        }
    }

    private void validarAcessoAoEstudante(UUID alunoId) {
        if (acessoEstudanteService != null) {
            acessoEstudanteService.validarAcessoAoEstudante(alunoId);
        }
    }

    private List<IndicadorReutilizavel> buscarEValidarIndicadores(List<UUID> indicadoresIds) {
        if (indicadoresIds == null || indicadoresIds.isEmpty()) {
            return Collections.emptyList();
        }

        List<UUID> idsUnicos = new ArrayList<>(new LinkedHashSet<>(indicadoresIds));
        List<IndicadorReutilizavel> indicadores = indicadorRepository.findAllById(idsUnicos);
        if (indicadores.size() != idsUnicos.size()) {
            throw new RegraDeNegocioException("Um ou mais Indicadores informados não foram encontrados.");
        }
        return indicadores;
    }
}
