package com.br.CLAI.service;

import com.br.CLAI.domain.Acompanhamento;
import com.br.CLAI.domain.Aluno;
import com.br.CLAI.domain.IndicadorReutilizavel;
import com.br.CLAI.domain.enums.StatusAluno;
import com.br.CLAI.dto.request.AlunoRequestDTO;
import com.br.CLAI.dto.response.AcompanhamentoResponseDTO;
import com.br.CLAI.dto.response.AlunoResponseDTO;
import com.br.CLAI.exception.ConflitoException;
import com.br.CLAI.exception.NaoEncontradoException;
import com.br.CLAI.exception.RegraDeNegocioException;
import com.br.CLAI.mapper.AlunoMapper;
import com.br.CLAI.repository.AcompanhamentoRepository;
import com.br.CLAI.repository.AlunoRepository;
import com.br.CLAI.repository.IndicadorReutilizavelRepository;
import com.br.CLAI.util.BuscaTextualUtils;
import com.br.CLAI.util.CpfUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class AlunoService {

    private static final String MSG_MATRICULA_DUPLICADA = "Já existe um aluno cadastrado com a matrícula informada.";
    private static final String MSG_CPF_DUPLICADO = "Já existe um aluno cadastrado com o CPF informado.";

    private final AlunoRepository alunoRepository;
    private final IndicadorReutilizavelRepository tagRepository;
    private final AlunoMapper mapper;
    private final AcompanhamentoRepository acompanhamentoRepository;
    private final AcessoEstudanteService acessoEstudanteService;

    public AlunoService(AlunoRepository alunoRepository,
                        IndicadorReutilizavelRepository tagRepository,
                        AlunoMapper mapper) {
        this(alunoRepository, tagRepository, mapper, null, null);
    }

    public AlunoService(AlunoRepository alunoRepository,
                        IndicadorReutilizavelRepository tagRepository,
                        AlunoMapper mapper,
                        AcompanhamentoRepository acompanhamentoRepository) {
        this(alunoRepository, tagRepository, mapper, acompanhamentoRepository, null);
    }

    @Autowired
    public AlunoService(AlunoRepository alunoRepository,
                        IndicadorReutilizavelRepository tagRepository,
                        AlunoMapper mapper,
                        AcompanhamentoRepository acompanhamentoRepository,
                        AcessoEstudanteService acessoEstudanteService) {
        this.alunoRepository = alunoRepository;
        this.tagRepository = tagRepository;
        this.mapper = mapper;
        this.acompanhamentoRepository = acompanhamentoRepository;
        this.acessoEstudanteService = acessoEstudanteService;
    }

    @Transactional
    public AlunoResponseDTO criar(AlunoRequestDTO dto, UUID usuarioId) {
        String matricula = dto.matricula().trim();
        if (alunoRepository.existsByMatricula(matricula)) {
            throw new ConflitoException(MSG_MATRICULA_DUPLICADA);
        }
        String cpf = CpfUtils.normalizar(dto.cpf());
        if (cpf != null && alunoRepository.existsByCpf(cpf)) {
            throw new ConflitoException(MSG_CPF_DUPLICADO);
        }

        Aluno aluno = new Aluno();
        aplicarDados(aluno, dto, matricula, cpf);
        aluno.setCriadoPor(usuarioId);
        aluno.setAtualizadoPor(usuarioId);

        Aluno salvo = salvar(aluno);

        if (acompanhamentoRepository != null && salvo.getId() != null) {
            List<Acompanhamento> existentes = acompanhamentoRepository.findByAlunoId(salvo.getId());
            if (existentes == null || existentes.isEmpty()) {
                Acompanhamento acompanhamento = new Acompanhamento(salvo, LocalDate.now());
                acompanhamento.setCriadoPor(usuarioId);
                acompanhamento.setAtualizadoPor(usuarioId);
                acompanhamentoRepository.save(acompanhamento);
            }
        }

        return mapper.toResponse(salvo);
    }

    @Transactional(readOnly = true)
    public AlunoResponseDTO buscarPorId(UUID id) {
        validarAcessoAoEstudante(id);
        return mapper.toResponse(buscarEntidade(id));
    }

    /**
     * Busca ou cria o acompanhamento único do estudante.
     * Intencionalmente sem {@code @Transactional} para que eventual {@link DataIntegrityViolationException}
     * em corrida concorrente no índice único do MongoDB não aborte uma transação ativa antes da leitura de fallback.
     */
    public AcompanhamentoResponseDTO buscarOuCriarAcompanhamento(UUID alunoId) {
        validarAcessoAoEstudante(alunoId);
        Aluno aluno = buscarEntidade(alunoId);
        if (acompanhamentoRepository == null) {
            throw new IllegalStateException("AcompanhamentoRepository não foi injetado.");
        }
        List<Acompanhamento> acompanhamentos = acompanhamentoRepository.findByAlunoId(alunoId);
        if (!acompanhamentos.isEmpty()) {
            Acompanhamento a = acompanhamentos.get(0);
            return new AcompanhamentoResponseDTO(a.getId(), a.getAluno().getId(), a.getDataInicio());
        }
        try {
            Acompanhamento novo = new Acompanhamento(aluno, LocalDate.now());
            novo.setCriadoPor(aluno.getCriadoPor());
            novo.setAtualizadoPor(aluno.getAtualizadoPor());
            Acompanhamento salvo = acompanhamentoRepository.save(novo);
            return new AcompanhamentoResponseDTO(salvo.getId(), salvo.getAluno().getId(), salvo.getDataInicio());
        } catch (DataIntegrityViolationException ex) {
            List<Acompanhamento> recuperados = acompanhamentoRepository.findByAlunoId(alunoId);
            if (!recuperados.isEmpty()) {
                Acompanhamento existente = recuperados.get(0);
                return new AcompanhamentoResponseDTO(existente.getId(), existente.getAluno().getId(), existente.getDataInicio());
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public Page<AlunoResponseDTO> listar(String termo, String curso, String turma, String tag,
                                         Boolean ativo, Pageable pageable) {
        String termoNorm = BuscaTextualUtils.normalizarTexto(termo);
        String cursoNorm = BuscaTextualUtils.normalizarTexto(curso);
        String turmaNorm = BuscaTextualUtils.normalizarTexto(turma);
        String tagNorm = BuscaTextualUtils.normalizarTexto(tag);
        Boolean ativoFiltro = ativo != null ? ativo : Boolean.TRUE;

        if (acessoEstudanteService != null) {
            var usuarioFiltro = acessoEstudanteService.obterFiltroUsuarioParaListagem();
            if (usuarioFiltro.isPresent()) {
                return alunoRepository.buscarComFiltrosPorUsuario(
                        termoNorm, cursoNorm, turmaNorm, tagNorm, ativoFiltro, usuarioFiltro.get(), pageable
                ).map(mapper::toResponse);
            }
        }

        return alunoRepository.buscarComFiltros(
                termoNorm, cursoNorm, turmaNorm, tagNorm, ativoFiltro, pageable
        ).map(mapper::toResponse);
    }

    private void validarAcessoAoEstudante(UUID alunoId) {
        if (acessoEstudanteService != null) {
            acessoEstudanteService.validarAcessoAoEstudante(alunoId);
        }
    }

    @Transactional
    public AlunoResponseDTO atualizar(UUID id, AlunoRequestDTO dto, UUID usuarioId) {
        validarAcessoAoEstudante(id);
        Aluno aluno = buscarEntidade(id);

        String matricula = dto.matricula().trim();
        if (alunoRepository.existsByMatriculaAndIdNot(matricula, id)) {
            throw new ConflitoException(MSG_MATRICULA_DUPLICADA);
        }
        String cpf = CpfUtils.normalizar(dto.cpf());
        if (cpf != null && alunoRepository.existsByCpfAndIdNot(cpf, id)) {
            throw new ConflitoException(MSG_CPF_DUPLICADO);
        }

        aplicarDados(aluno, dto, matricula, cpf);
        aluno.setAtualizadoPor(usuarioId);
        aluno.setAtualizadoEm(LocalDateTime.now());

        return mapper.toResponse(salvar(aluno));
    }

    @Transactional
    public void inativar(UUID id, StatusAluno novoStatus, UUID usuarioId) {
        validarAcessoAoEstudante(id);
        StatusAluno status = novoStatus != null ? novoStatus : StatusAluno.INATIVO;
        if (!status.isEncerrado()) {
            throw new RegraDeNegocioException("A inativação só aceita os status INATIVO ou EVADIDO.");
        }

        Aluno aluno = buscarEntidade(id);
        aluno.setStatus(status);
        aluno.setAtivo(Boolean.FALSE);
        aluno.setAtualizadoPor(usuarioId);
        aluno.setAtualizadoEm(LocalDateTime.now());
        salvar(aluno);
    }

    private Aluno buscarEntidade(UUID id) {
        return alunoRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Aluno não encontrado com o ID fornecido."));
    }

    private void aplicarDados(Aluno aluno, AlunoRequestDTO dto, String matricula, String cpf) {
        aluno.setNomeCompleto(dto.nomeCompleto().trim());
        aluno.setMatricula(matricula);
        aluno.setCpf(cpf);
        aluno.setCurso(dto.curso().trim());
        aluno.setTurma(dto.turma().trim());
        aluno.setFotoUrl(normalizarFotoUrl(dto.fotoUrl()));
        aluno.setStatus(dto.status());
        aluno.setAtivo(!dto.status().isEncerrado());
        aluno.setTagsDificuldade(new LinkedHashSet<>(buscarTags(dto.tagsDificuldadeIds())));
    }

    private String normalizarFotoUrl(String fotoUrl) {
        if (fotoUrl == null) {
            return null;
        }
        String trimmed = fotoUrl.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private List<IndicadorReutilizavel> buscarTags(List<UUID> ids) {
        List<UUID> idsUnicos = new java.util.ArrayList<>(new LinkedHashSet<>(ids));
        List<IndicadorReutilizavel> tags = tagRepository.findAllById(idsUnicos);
        if (tags.size() != idsUnicos.size()) {
            throw new RegraDeNegocioException("Uma ou mais tags de deficiência informadas não foram encontradas.");
        }
        return tags;
    }

    /** Persiste o aluno tratando violações de índice único (matrícula/CPF) em cenários concorrentes. */
    private Aluno salvar(Aluno aluno) {
        try {
            return alunoRepository.save(aluno);
        } catch (DataIntegrityViolationException e) {
            String msg = e.getMostSpecificCause() != null ? e.getMostSpecificCause().getMessage() : e.getMessage();
            if (msg != null && msg.toLowerCase(Locale.ROOT).contains("cpf")) {
                throw new ConflitoException(MSG_CPF_DUPLICADO);
            }
            if (msg == null || msg.toLowerCase(Locale.ROOT).contains("matricula")
                    || msg.toLowerCase(Locale.ROOT).contains("unique")
                    || msg.toLowerCase(Locale.ROOT).contains("duplicate")) {
                throw new ConflitoException(MSG_MATRICULA_DUPLICADA);
            }
            throw e;
        }
    }
}
