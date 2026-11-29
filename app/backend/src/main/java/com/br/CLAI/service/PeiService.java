package com.br.CLAI.service;

import com.br.CLAI.domain.Acompanhamento;
import com.br.CLAI.domain.Pea;
import com.br.CLAI.domain.Pei;
import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.dto.request.PeiRequestDTO;
import com.br.CLAI.dto.request.PeiUpdateDTO;
import com.br.CLAI.dto.response.PeaResponseDTO;
import com.br.CLAI.dto.response.PeiResponseDTO;
import com.br.CLAI.exception.AcessoNegadoException;
import com.br.CLAI.exception.NaoEncontradoException;
import com.br.CLAI.mapper.PeaMapper;
import com.br.CLAI.mapper.PeiMapper;
import com.br.CLAI.repository.AcompanhamentoRepository;
import com.br.CLAI.repository.PeaRepository;
import com.br.CLAI.repository.PeiRepository;
import com.br.CLAI.security.RbacGuard;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class PeiService {

    private static final String PERFIL_PROFESSOR = "Professor";

    private final PeiRepository repository;
    private final AcompanhamentoRepository acompanhamentoRepository;
    private final PeaRepository peaRepository;
    private final PeiMapper mapper;
    private final PeaMapper peaMapper;
    private final AcessoEstudanteService acessoEstudanteService;
    private final RbacGuard rbacGuard;

    public PeiService(
            PeiRepository repository,
            AcompanhamentoRepository acompanhamentoRepository,
            PeaRepository peaRepository,
            PeiMapper mapper,
            PeaMapper peaMapper) {
        this(repository, acompanhamentoRepository, peaRepository, mapper, peaMapper, null, new RbacGuard());
    }

    public PeiService(
            PeiRepository repository,
            AcompanhamentoRepository acompanhamentoRepository,
            PeaRepository peaRepository,
            PeiMapper mapper,
            PeaMapper peaMapper,
            AcessoEstudanteService acessoEstudanteService) {
        this(repository, acompanhamentoRepository, peaRepository, mapper, peaMapper, acessoEstudanteService, new RbacGuard());
    }

    @Autowired
    public PeiService(
            PeiRepository repository,
            AcompanhamentoRepository acompanhamentoRepository,
            PeaRepository peaRepository,
            PeiMapper mapper,
            PeaMapper peaMapper,
            AcessoEstudanteService acessoEstudanteService,
            RbacGuard rbacGuard) {

        this.repository = repository;
        this.acompanhamentoRepository = acompanhamentoRepository;
        this.peaRepository = peaRepository;
        this.mapper = mapper;
        this.peaMapper = peaMapper;
        this.acessoEstudanteService = acessoEstudanteService;
        this.rbacGuard = rbacGuard != null ? rbacGuard : new RbacGuard();
    }

    @Transactional(readOnly = true)
    public List<PeiResponseDTO> listarTodos() {
        boolean incluirRoles = rbacGuard.isCoordenador();
        var usuarioFiltro = acessoEstudanteService != null
                ? acessoEstudanteService.obterFiltroUsuarioParaListagem()
                : java.util.Optional.<UUID>empty();
        List<Pei> encontrados = usuarioFiltro.isPresent()
                ? repository.findAllAcessiveisAoUsuario(usuarioFiltro.get())
                : repository.findAll();

        return OrdenacaoAuditoria.ordenarPorAtualizacaoDesc(encontrados)
                .stream()
                .map(p -> mapper.toResponse(p, incluirRoles))
                .toList();
    }

    @Transactional(readOnly = true)
    public PeiResponseDTO buscarPorId(UUID id) {
        Pei pei = buscarEntidade(id);
        validarAcessoPorAcompanhamento(pei.getAcompanhamento());
        return mapper.toResponse(pei, rbacGuard.isCoordenador());
    }

    @Transactional(readOnly = true)
    public List<PeiResponseDTO> listarPorAcompanhamento(UUID acompanhamentoId) {
        acompanhamentoRepository.findById(acompanhamentoId)
                .ifPresent(this::validarAcessoPorAcompanhamento);
        boolean incluirRoles = rbacGuard.isCoordenador();

        return OrdenacaoAuditoria.ordenarPorAtualizacaoDesc(
                        repository.findByAcompanhamentoId(acompanhamentoId)
                )
                .stream()
                .map(p -> mapper.toResponse(p, incluirRoles))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PeiResponseDTO> listarPorAluno(UUID alunoId) {
        validarAcessoAoEstudante(alunoId);
        boolean incluirRoles = rbacGuard.isCoordenador();

        return OrdenacaoAuditoria.ordenarPorAtualizacaoDesc(
                        repository.findByAcompanhamento_Aluno_Id(alunoId)
                )
                .stream()
                .map(p -> mapper.toResponse(p, incluirRoles))
                .toList();
    }

    /**
     * TA3.2 - Anexos sensíveis do PEI (os PEAs anexados ao plano, conforme o Anexo III).
     * Por padrão restrito ao Coordenador da CLAI; o Professor (e demais perfis) só pode
     * visualizar se o Coordenador tiver liberado explicitamente seu perfil neste PEI.
     */
    @Transactional(readOnly = true)
    public List<PeaResponseDTO> listarAnexosSensiveis(UUID id) {
        return listarAnexosSensiveis(id, null);
    }

    @Transactional(readOnly = true)
    public List<PeaResponseDTO> listarAnexosSensiveis(UUID id, String perfil) {
        Pei pei = buscarEntidade(id);
        validarAcessoPorAcompanhamento(pei.getAcompanhamento());

        if (perfil != null && PERFIL_PROFESSOR.equalsIgnoreCase(perfil.trim())
                && !pei.isRolePermitidaParaAnexos(Role.PROFESSOR)) {
            throw new AcessoNegadoException(
                    "O perfil Professor não tem permissão para acessar os anexos sensíveis do PEI sem liberação da Coordenação."
            );
        }

        Usuario usuarioAtual = rbacGuard.getUsuarioAutenticado().orElse(null);
        if (usuarioAtual != null) {
            if (!Boolean.TRUE.equals(usuarioAtual.getAcessoAtivo())
                    || !pei.isRolePermitidaParaAnexos(usuarioAtual.getRole())) {
                throw new AcessoNegadoException(
                        "Acesso negado: os anexos do PEI estão bloqueados para o seu perfil e exigem liberação expressa da Coordenação da CLAI."
                );
            }
        }

        return OrdenacaoAuditoria.ordenarPorCriacaoDesc(
                        peaRepository.findByAcompanhamentoId(pei.getAcompanhamento().getId())
                )
                .stream()
                .map(peaMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean possuiLiberacaoAnexosParaUsuarioAtual(UUID peiId) {
        Usuario usuario = rbacGuard.getUsuarioAutenticado().orElse(null);
        if (usuario == null || !Boolean.TRUE.equals(usuario.getAcessoAtivo()) || usuario.getRole() == null) {
            return false;
        }
        return repository.findById(peiId)
                .map(pei -> pei.isRolePermitidaParaAnexos(usuario.getRole()))
                .orElse(false);
    }

    @Transactional
    public PeiResponseDTO atualizarPermissoesAnexos(
            UUID peiId,
            Set<Role> rolesPermitidas,
            Jwt jwtAutenticado
    ) {
        Usuario viaJwt = jwtAutenticado != null ? rbacGuard.converterJwtParaUsuario(jwtAutenticado) : null;
        Usuario usuario = viaJwt != null ? viaJwt : rbacGuard.getUsuarioAutenticado().orElse(null);

        if (usuario == null || !Boolean.TRUE.equals(usuario.getAcessoAtivo()) || usuario.getRole() != Role.COORDENADOR) {
            throw new AcessoNegadoException(
                    "Acesso negado: apenas a Coordenação da CLAI pode liberar ou revogar o acesso aos anexos do PEI."
            );
        }

        Pei pei = buscarEntidade(peiId);
        Set<Role> rolesSanitizadas = new LinkedHashSet<>();
        if (rolesPermitidas != null) {
            for (Role role : rolesPermitidas) {
                if (role != null && role != Role.COORDENADOR) {
                    rolesSanitizadas.add(role);
                }
            }
        }

        pei.setRolesPermitidasAnexos(rolesSanitizadas);
        if (usuario.getId() != null) {
            pei.setAtualizadoPor(usuario.getId());
        }
        pei.setAtualizadoEm(LocalDateTime.now());

        Pei salvo = repository.save(pei);
        return mapper.toResponse(salvo, true);
    }

    @Transactional
    public PeiResponseDTO criar(PeiRequestDTO dto, UUID usuarioId) {
        validarUsuarioResponsavel(usuarioId);

        Acompanhamento acompanhamento = acompanhamentoRepository
                .findById(dto.acompanhamentoId())
                .orElseThrow(() ->
                        new NaoEncontradoException("Acompanhamento não encontrado."));
        validarAcessoPorAcompanhamento(acompanhamento);

        Pei pei = mapper.toEntity(dto, acompanhamento);

        pei.setCriadoPor(usuarioId);
        pei.setAtualizadoPor(usuarioId);

        return mapper.toResponse(repository.save(pei), rbacGuard.isCoordenador());
    }

    @Transactional
    public PeiResponseDTO atualizar(UUID id, PeiUpdateDTO dto, UUID usuarioId) {
        validarUsuarioResponsavel(usuarioId);

        Pei pei = buscarEntidade(id);
        validarAcessoPorAcompanhamento(pei.getAcompanhamento());

        mapper.updateEntityFromDto(pei, dto);

        pei.setAtualizadoPor(usuarioId);

        return mapper.toResponse(repository.save(pei), rbacGuard.isCoordenador());
    }

    /**
     * TA3.4 - Soft delete: desfaz antes os vínculos diretos {@code pea.pei} para impedir
     * {@code EntityNotFoundException} em leituras de PEA após o {@code @SoftDelete} do PEI.
     */
    @Transactional
    public void inativar(UUID id, UUID usuarioId) {
        validarUsuarioResponsavel(usuarioId);

        Pei pei = buscarEntidade(id);
        validarAcessoPorAcompanhamento(pei.getAcompanhamento());

        if (peaRepository != null) {
            List<Pea> peasVinculados = peaRepository.findByPeiId(id);
            if (peasVinculados != null && !peasVinculados.isEmpty()) {
                for (Pea pea : peasVinculados) {
                    pea.setPei(null);
                    peaRepository.save(pea);
                }
                peaRepository.flush();
            }
        }

        pei.setAtualizadoPor(usuarioId);
        repository.save(pei);

        repository.delete(pei);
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

    private void validarAcessoPorAcompanhamento(Acompanhamento acompanhamento) {
        if (acompanhamento != null && acompanhamento.getAluno() != null) {
            validarAcessoAoEstudante(acompanhamento.getAluno().getId());
        }
    }

    private Pei buscarEntidade(UUID id) {
        return repository.findById(id)
                .orElseThrow(() ->
                        new NaoEncontradoException("PEI não encontrado com o ID fornecido."));
    }
}
