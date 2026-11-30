package com.br.CLAI.service;

import com.br.CLAI.domain.Acompanhamento;
import com.br.CLAI.domain.Pea;
import com.br.CLAI.domain.Pei;
import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.dto.request.PeaRequestDTO;
import com.br.CLAI.dto.request.PeaUpdateDTO;
import com.br.CLAI.dto.response.PeaResponseDTO;
import com.br.CLAI.exception.AcessoNegadoException;
import com.br.CLAI.exception.NaoEncontradoException;
import com.br.CLAI.exception.RegraDeNegocioException;
import com.br.CLAI.mapper.PeaMapper;
import com.br.CLAI.repository.AcompanhamentoRepository;
import com.br.CLAI.repository.PeaRepository;
import com.br.CLAI.repository.PeiRepository;
import com.br.CLAI.security.RbacGuard;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PeaService {

    private final PeaRepository repository;
    private final AcompanhamentoRepository acompanhamentoRepository;
    private final PeiRepository peiRepository;
    private final PeaMapper mapper;
    private final AcessoEstudanteService acessoEstudanteService;
    private final RbacGuard rbacGuard;

    public PeaService(
            PeaRepository repository,
            AcompanhamentoRepository acompanhamentoRepository,
            PeaMapper mapper) {
        this(repository, acompanhamentoRepository, null, mapper, null, new RbacGuard());
    }

    public PeaService(
            PeaRepository repository,
            AcompanhamentoRepository acompanhamentoRepository,
            PeiRepository peiRepository,
            PeaMapper mapper) {
        this(repository, acompanhamentoRepository, peiRepository, mapper, null, new RbacGuard());
    }

    public PeaService(
            PeaRepository repository,
            AcompanhamentoRepository acompanhamentoRepository,
            PeiRepository peiRepository,
            PeaMapper mapper,
            AcessoEstudanteService acessoEstudanteService) {
        this(repository, acompanhamentoRepository, peiRepository, mapper, acessoEstudanteService, new RbacGuard());
    }

    @Autowired
    public PeaService(
            PeaRepository repository,
            AcompanhamentoRepository acompanhamentoRepository,
            PeiRepository peiRepository,
            PeaMapper mapper,
            AcessoEstudanteService acessoEstudanteService,
            RbacGuard rbacGuard) {

        this.repository = repository;
        this.acompanhamentoRepository = acompanhamentoRepository;
        this.peiRepository = peiRepository;
        this.mapper = mapper;
        this.acessoEstudanteService = acessoEstudanteService;
        this.rbacGuard = rbacGuard != null ? rbacGuard : new RbacGuard();
    }

    @Transactional(readOnly = true)
    public List<PeaResponseDTO> listarTodos() {
        var usuarioFiltro = acessoEstudanteService != null
                ? acessoEstudanteService.obterFiltroUsuarioParaListagem()
                : java.util.Optional.<UUID>empty();
        List<Pea> encontrados = usuarioFiltro.isPresent()
                ? repository.findAllAcessiveisAoUsuario(usuarioFiltro.get())
                : repository.findAll();

        return OrdenacaoAuditoria.ordenarPorCriacaoDesc(encontrados)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PeaResponseDTO buscarPorId(UUID id) {
        Pea pea = repository.findById(id)
                .orElseThrow(() ->
                        new NaoEncontradoException(
                                "PEA não encontrado com o ID fornecido."
                        ));
        validarAcessoPorAcompanhamento(pea.getAcompanhamento());

        return mapper.toResponse(pea);
    }

    @Transactional(readOnly = true)
    public List<PeaResponseDTO> listarPorAcompanhamento(UUID acompanhamentoId) {
        acompanhamentoRepository.findById(acompanhamentoId)
                .ifPresent(this::validarAcessoPorAcompanhamento);

        return OrdenacaoAuditoria.ordenarPorCriacaoDesc(
                        repository.findByAcompanhamentoId(acompanhamentoId)
                )
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PeaResponseDTO> listarPorAluno(UUID alunoId) {
        validarAcessoAoEstudante(alunoId);

        return OrdenacaoAuditoria.ordenarPorCriacaoDesc(
                        repository.findByAcompanhamento_Aluno_Id(alunoId)
                )
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * Lista os anexos (PEAs) vinculados a um PEI específico.
     * Para o perfil PROFESSOR (e ALUNO_APOIADOR), exige que o Coordenador tenha liberado
     * explicitamente a visualização dos anexos daquele PEI.
     */
    @Transactional(readOnly = true)
    public List<PeaResponseDTO> listarPorPei(UUID peiId) {
        Pei peiConsultado = null;
        if (peiRepository != null) {
            peiConsultado = peiRepository.findById(peiId)
                    .orElseThrow(() -> new NaoEncontradoException("PEI não encontrado com o ID fornecido."));
            validarAcessoPorAcompanhamento(peiConsultado.getAcompanhamento());
            validarLiberacaoAnexosDoPeiParaProfessor(peiConsultado);
        }

        Map<UUID, Pea> consolidados = new LinkedHashMap<>();

        for (Pea p : repository.findByPeiId(peiId)) {
            if (p.getId() != null) {
                consolidados.put(p.getId(), p);
            }
        }

        if (peiConsultado != null
                && peiConsultado.getAcompanhamento() != null
                && peiConsultado.getAcompanhamento().getId() != null) {
            List<Pea> doAcompanhamento = repository.findByAcompanhamentoId(peiConsultado.getAcompanhamento().getId());
            for (Pea p : doAcompanhamento) {
                if (p.getId() != null && (p.getPei() == null || peiId.equals(p.getPei().getId()))) {
                    consolidados.putIfAbsent(p.getId(), p);
                }
            }
        }

        return OrdenacaoAuditoria.ordenarPorCriacaoDesc(List.copyOf(consolidados.values()))
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public PeaResponseDTO criar(
            PeaRequestDTO dto,
            UUID usuarioId) {

        validarUsuarioResponsavel(usuarioId);

        Acompanhamento acompanhamento =
                acompanhamentoRepository
                        .findById(dto.acompanhamentoId())
                        .orElseThrow(() ->
                                new NaoEncontradoException(
                                        "Acompanhamento não encontrado."
                                ));
        validarAcessoPorAcompanhamento(acompanhamento);

        Pei peiVinculado = resolverPeiVinculado(dto.peiId(), acompanhamento.getId());

        Pea pea = mapper.toEntity(
                dto,
                acompanhamento,
                peiVinculado
        );

        pea.setCriadoPor(usuarioId);
        pea.setAtualizadoPor(usuarioId);

        Pea salvo = repository.save(pea);

        return mapper.toResponse(salvo);
    }

    @Transactional
    public PeaResponseDTO atualizar(
            UUID id,
            PeaUpdateDTO dto,
            UUID usuarioId) {

        validarUsuarioResponsavel(usuarioId);

        Pea pea = repository.findById(id)
                .orElseThrow(() ->
                        new NaoEncontradoException(
                                "PEA não encontrado com o ID fornecido."
                        ));
        validarAcessoPorAcompanhamento(pea.getAcompanhamento());

        if (dto.peiId() != null && peiRepository != null) {
            Pei pei = peiRepository.findById(dto.peiId())
                    .orElseThrow(() -> new NaoEncontradoException("PEI não encontrado com o ID fornecido."));
            validarPertencimentoDoPeiAoAcompanhamento(pei, pea.getAcompanhamento() != null ? pea.getAcompanhamento().getId() : null);
            pea.setPei(pei);
        }

        mapper.updateEntityFromDto(pea, dto);

        pea.setAtualizadoPor(usuarioId);

        Pea salvo = repository.save(pea);

        return mapper.toResponse(salvo);
    }

    @Transactional
    public void excluir(
            UUID id,
            UUID usuarioId) {

        validarUsuarioResponsavel(usuarioId);

        Pea pea = repository.findById(id)
                .orElseThrow(() ->
                        new NaoEncontradoException(
                                "PEA não encontrado com o ID fornecido."
                        ));
        validarAcessoPorAcompanhamento(pea.getAcompanhamento());

        pea.setAtualizadoPor(usuarioId);

        repository.save(pea);

        repository.delete(pea);
    }

    private void validarLiberacaoAnexosDoPeiParaProfessor(Pei pei) {
        Usuario usuario = rbacGuard.getUsuarioAutenticado().orElse(null);
        if (usuario == null || usuario.getRole() == null) {
            return;
        }
        if ((usuario.getRole() == Role.PROFESSOR || usuario.getRole() == Role.ALUNO_APOIADOR)
                && !pei.isRolePermitidaParaAnexos(usuario.getRole())) {
            throw new AcessoNegadoException(
                    "Acesso negado: os anexos deste PEI estão bloqueados para o seu perfil e exigem liberação da Coordenação da CLAI."
            );
        }
    }

    private void validarPertencimentoDoPeiAoAcompanhamento(Pei pei, UUID acompanhamentoId) {
        if (pei != null
                && acompanhamentoId != null
                && (pei.getAcompanhamento() == null || !acompanhamentoId.equals(pei.getAcompanhamento().getId()))) {
            throw new RegraDeNegocioException(
                    "O PEI informado não pertence ao mesmo acompanhamento do estudante deste PEA."
            );
        }
    }

    private void validarAcessoAoEstudante(UUID alunoId) {
        if (acessoEstudanteService != null) {
            acessoEstudanteService.validarAcessoAoEstudante(alunoId);
        }
    }

    private void validarAcessoPorAcompanhamento(Acompanhamento acompanhamento) {
        if (acompanhamento != null && acompanhamento.getAluno() != null) {
            validarAcessoAoEstudante(acompanhamento.getAluno().getId());
        }
    }

    private Pei resolverPeiVinculado(UUID peiIdExplicito, UUID acompanhamentoId) {
        if (peiRepository == null) {
            return null;
        }
        if (peiIdExplicito != null) {
            Pei pei = peiRepository.findById(peiIdExplicito)
                    .orElseThrow(() -> new NaoEncontradoException("PEI não encontrado com o ID fornecido."));
            validarPertencimentoDoPeiAoAcompanhamento(pei, acompanhamentoId);
            return pei;
        }
        if (acompanhamentoId != null) {
            List<Pei> peis = OrdenacaoAuditoria.ordenarPorAtualizacaoDesc(
                    peiRepository.findByAcompanhamentoId(acompanhamentoId)
            );
            if (!peis.isEmpty()) {
                return peis.getFirst();
            }
        }
        return null;
    }

    private void validarUsuarioResponsavel(UUID usuarioId) {
        if (usuarioId == null) {
            throw new AuthenticationCredentialsNotFoundException(
                    "Autenticação obrigatória para acessar este recurso."
            );
        }
    }
}
