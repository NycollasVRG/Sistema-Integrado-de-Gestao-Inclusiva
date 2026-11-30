package com.br.CLAI.service;

import com.br.CLAI.domain.Aluno;
import com.br.CLAI.domain.Cargo;
import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.VinculoEstudanteProfissional;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.dto.request.SincronizarVinculosRequestDTO;
import com.br.CLAI.dto.request.VinculoEstudanteRequestDTO;
import com.br.CLAI.dto.response.ProfissionalVinculoResponseDTO;
import com.br.CLAI.dto.response.VinculoEstudanteResponseDTO;
import com.br.CLAI.exception.ConflitoException;
import com.br.CLAI.exception.NaoEncontradoException;
import com.br.CLAI.exception.RegraDeNegocioException;
import com.br.CLAI.repository.AlunoRepository;
import com.br.CLAI.repository.CargoRepository;
import com.br.CLAI.repository.UsuarioRepository;
import com.br.CLAI.repository.VinculoEstudanteProfissionalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Serviço de gestão dos vínculos entre estudantes e profissionais (professores e outros cargos).
 * Operações restritas exclusivamente ao Coordenador da CLAI.
 */
@Service
public class VinculoEstudanteService {

    private static final String MSG_PROFISSIONAL_NAO_ENCONTRADO =
            "Profissional não encontrado com o ID informado.";
    private static final String MSG_PROFISSIONAL_INATIVO =
            "Não é possível vincular estudantes a um profissional com acesso inativo.";
    private static final String MSG_ESTUDANTE_NAO_ENCONTRADO =
            "Estudante não encontrado com o ID informado.";
    private static final String MSG_VINCULO_DUPLICADO =
            "Este estudante já está vinculado ao profissional informado.";

    private final VinculoEstudanteProfissionalRepository vinculoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlunoRepository alunoRepository;
    private final CargoRepository cargoRepository;

    public VinculoEstudanteService(
            VinculoEstudanteProfissionalRepository vinculoRepository,
            UsuarioRepository usuarioRepository,
            AlunoRepository alunoRepository,
            CargoRepository cargoRepository
    ) {
        this.vinculoRepository = vinculoRepository;
        this.usuarioRepository = usuarioRepository;
        this.alunoRepository = alunoRepository;
        this.cargoRepository = cargoRepository;
    }

    @Transactional(readOnly = true)
    public List<ProfissionalVinculoResponseDTO> listarProfissionais(Role role, String busca, Boolean apenasAtivos) {
        Map<UUID, Long> contagemPorUsuario = new HashMap<>();
        for (Object[] linha : vinculoRepository.contarVinculosAgrupadosPorUsuario()) {
            UUID uId = (UUID) linha[0];
            Long total = (Long) linha[1];
            if (uId != null && total != null) {
                contagemPorUsuario.put(uId, total);
            }
        }

        String termo = busca != null ? busca.trim().toLowerCase(Locale.ROOT) : "";

        return usuarioRepository.findAll().stream()
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> !Boolean.TRUE.equals(apenasAtivos) || Boolean.TRUE.equals(u.getAcessoAtivo()))
                .filter(u -> termo.isEmpty() || correspondeBuscaUsuario(u, termo))
                .sorted(Comparator.comparing(
                        u -> u.getNome() != null ? u.getNome().toLowerCase(Locale.ROOT) : ""
                ))
                .map(u -> ProfissionalVinculoResponseDTO.fromEntity(
                        u,
                        contagemPorUsuario.getOrDefault(u.getId(), 0L)
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VinculoEstudanteResponseDTO> listar(UUID usuarioId, UUID alunoId, UUID cargoId, Role role) {
        return vinculoRepository.findAllComDetalhes().stream()
                .filter(v -> usuarioId == null || (v.getUsuario() != null && usuarioId.equals(v.getUsuario().getId())))
                .filter(v -> alunoId == null || (v.getAluno() != null && alunoId.equals(v.getAluno().getId())))
                .filter(v -> cargoId == null || (v.getCargo() != null && cargoId.equals(v.getCargo().getId())))
                .filter(v -> role == null || (v.getUsuario() != null && role == v.getUsuario().getRole()))
                .map(VinculoEstudanteResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VinculoEstudanteResponseDTO> listarPorProfissional(UUID usuarioId) {
        exigirProfissionalExistente(usuarioId);
        return vinculoRepository.findByUsuarioIdOrderByAlunoNomeCompletoAsc(usuarioId).stream()
                .map(VinculoEstudanteResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VinculoEstudanteResponseDTO> listarPorEstudante(UUID alunoId) {
        if (alunoId == null) {
            throw new RegraDeNegocioException(MSG_ESTUDANTE_NAO_ENCONTRADO);
        }
        if (!alunoRepository.existsById(alunoId)) {
            throw new NaoEncontradoException(MSG_ESTUDANTE_NAO_ENCONTRADO);
        }
        return vinculoRepository.findByAlunoIdOrderByUsuarioNomeAsc(alunoId).stream()
                .map(VinculoEstudanteResponseDTO::fromEntity)
                .toList();
    }

    @Transactional
    public VinculoEstudanteResponseDTO vincular(VinculoEstudanteRequestDTO dto, UUID coordenadorId) {
        Usuario profissional = exigirProfissionalAtivo(dto.usuarioId());
        Aluno aluno = alunoRepository.findById(dto.alunoId())
                .orElseThrow(() -> new NaoEncontradoException(MSG_ESTUDANTE_NAO_ENCONTRADO));

        if (vinculoRepository.existsByUsuarioIdAndAlunoId(profissional.getId(), aluno.getId())) {
            throw new ConflitoException(MSG_VINCULO_DUPLICADO);
        }

        Cargo cargo = resolverCargo(dto.cargoId(), profissional);
        String observacao = normalizarObservacao(dto.observacao());

        VinculoEstudanteProfissional vinculo = new VinculoEstudanteProfissional(
                profissional,
                aluno,
                cargo,
                observacao
        );
        vinculo.setCriadoPor(coordenadorId);
        vinculo.setAtualizadoPor(coordenadorId);

        VinculoEstudanteProfissional salvo = vinculoRepository.saveAndFlush(vinculo);
        return VinculoEstudanteResponseDTO.fromEntity(salvo);
    }

    @Transactional
    public List<VinculoEstudanteResponseDTO> sincronizarEstudantesDoProfissional(
            UUID usuarioId,
            SincronizarVinculosRequestDTO dto,
            UUID coordenadorId
    ) {
        Usuario profissional = exigirProfissionalAtivo(usuarioId);
        Cargo cargo = resolverCargo(dto.cargoId(), profissional);
        String observacao = normalizarObservacao(dto.observacao());

        Set<UUID> desejados = new LinkedHashSet<>();
        if (dto.alunosIds() != null) {
            for (UUID alunoId : dto.alunosIds()) {
                if (alunoId == null) {
                    throw new RegraDeNegocioException("A lista de estudantes contém um identificador nulo.");
                }
                desejados.add(alunoId);
            }
        }

        Map<UUID, Aluno> alunosPorId = new HashMap<>();
        if (!desejados.isEmpty()) {
            List<Aluno> encontrados = alunoRepository.findAllById(desejados);
            if (encontrados.size() != desejados.size()) {
                throw new RegraDeNegocioException(
                        "Um ou mais estudantes informados não foram encontrados."
                );
            }
            for (Aluno a : encontrados) {
                alunosPorId.put(a.getId(), a);
            }
        }

        List<VinculoEstudanteProfissional> atuais =
                vinculoRepository.findByUsuarioIdOrderByAlunoNomeCompletoAsc(profissional.getId());

        Map<UUID, VinculoEstudanteProfissional> atuaisPorAlunoId = new HashMap<>();
        for (VinculoEstudanteProfissional v : atuais) {
            UUID alunoAtualId = v.getAluno().getId();
            if (!desejados.contains(alunoAtualId)) {
                v.setAtualizadoPor(coordenadorId);
                vinculoRepository.save(v);
                vinculoRepository.delete(v);
            } else {
                atuaisPorAlunoId.put(alunoAtualId, v);
                if (dto.cargoId() != null) {
                    v.setCargo(cargo);
                }
                if (dto.observacao() != null) {
                    v.setObservacao(observacao);
                }
                v.setAtualizadoPor(coordenadorId);
                vinculoRepository.save(v);
            }
        }

        for (UUID alunoId : desejados) {
            if (!atuaisPorAlunoId.containsKey(alunoId)) {
                VinculoEstudanteProfissional novo = new VinculoEstudanteProfissional(
                        profissional,
                        alunosPorId.get(alunoId),
                        cargo,
                        observacao
                );
                novo.setCriadoPor(coordenadorId);
                novo.setAtualizadoPor(coordenadorId);
                vinculoRepository.save(novo);
            }
        }

        vinculoRepository.flush();

        return vinculoRepository.findByUsuarioIdOrderByAlunoNomeCompletoAsc(profissional.getId()).stream()
                .map(VinculoEstudanteResponseDTO::fromEntity)
                .toList();
    }

    @Transactional
    public void desvincular(UUID vinculoId, UUID coordenadorId) {
        VinculoEstudanteProfissional vinculo = vinculoRepository.findById(vinculoId)
                .orElseThrow(() -> new NaoEncontradoException("Vínculo não encontrado com o ID: " + vinculoId));

        vinculo.setAtualizadoPor(coordenadorId);
        vinculoRepository.save(vinculo);
        vinculoRepository.delete(vinculo);
    }

    private Usuario exigirProfissionalExistente(UUID usuarioId) {
        if (usuarioId == null) {
            throw new RegraDeNegocioException(MSG_PROFISSIONAL_NAO_ENCONTRADO);
        }
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new NaoEncontradoException(MSG_PROFISSIONAL_NAO_ENCONTRADO));
    }

    private Usuario exigirProfissionalAtivo(UUID usuarioId) {
        Usuario profissional = exigirProfissionalExistente(usuarioId);
        if (!Boolean.TRUE.equals(profissional.getAcessoAtivo())) {
            throw new RegraDeNegocioException(MSG_PROFISSIONAL_INATIVO);
        }
        return profissional;
    }

    private Cargo resolverCargo(UUID cargoId, Usuario profissional) {
        if (cargoId != null) {
            Cargo cargo = cargoRepository.findById(cargoId)
                    .orElseThrow(() -> new NaoEncontradoException("Cargo não encontrado com o ID informado."));
            if (!Boolean.TRUE.equals(cargo.getAtivo())) {
                throw new RegraDeNegocioException("Não é possível vincular utilizando um cargo inativo.");
            }
            return cargo;
        }

        if (profissional.getRole() != null) {
            return cargoRepository.findByCodigoIgnoreCase(profissional.getRole().name())
                    .filter(c -> Boolean.TRUE.equals(c.getAtivo()))
                    .orElse(null);
        }
        return null;
    }

    private String normalizarObservacao(String observacao) {
        if (observacao == null) {
            return null;
        }
        String limpa = observacao.trim();
        return limpa.isEmpty() ? null : limpa;
    }

    private boolean correspondeBuscaUsuario(Usuario usuario, String termo) {
        return (usuario.getNome() != null && usuario.getNome().toLowerCase(Locale.ROOT).contains(termo))
                || (usuario.getUsername() != null && usuario.getUsername().toLowerCase(Locale.ROOT).contains(termo))
                || (usuario.getRole() != null && usuario.getRole().name().toLowerCase(Locale.ROOT).contains(termo));
    }
}
