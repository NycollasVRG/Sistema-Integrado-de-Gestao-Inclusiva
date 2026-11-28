package com.br.CLAI.service;

import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.exception.AcessoNegadoException;
import com.br.CLAI.repository.VinculoEstudanteProfissionalRepository;
import com.br.CLAI.security.RbacGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Serviço centralizado que aplica a política de visibilidade de estudantes por vínculo:
 * - ADMIN e COORDENADOR: acesso amplo a todos os estudantes.
 * - PROFESSOR e ALUNO_APOIADOR: acesso estrito apenas aos estudantes explicitamente vinculados.
 * - CLAI_PSICOPEDAGOGO: acesso condicional (sem vínculos vê todos; com 1+ vínculos vê apenas os vinculados).
 */
@Service
public class AcessoEstudanteService {

    public static final String MSG_SEM_VINCULO =
            "Você não possui vínculo de responsabilidade com este estudante.";

    private final VinculoEstudanteProfissionalRepository vinculoRepository;
    private final RbacGuard rbacGuard;

    public AcessoEstudanteService(
            VinculoEstudanteProfissionalRepository vinculoRepository,
            RbacGuard rbacGuard
    ) {
        this.vinculoRepository = vinculoRepository;
        this.rbacGuard = rbacGuard;
    }

    @Transactional(readOnly = true)
    public boolean deveFiltrarPorVinculo(Usuario usuario) {
        if (usuario == null || usuario.getId() == null || usuario.getRole() == null) {
            return false;
        }
        Role role = usuario.getRole();
        if (role == Role.ADMIN || role == Role.COORDENADOR) {
            return false;
        }
        if (role == Role.PROFESSOR || role == Role.ALUNO_APOIADOR) {
            return true;
        }
        if (role == Role.CLAI_PSICOPEDAGOGO) {
            return vinculoRepository.existsByUsuarioId(usuario.getId());
        }
        return vinculoRepository.existsByUsuarioId(usuario.getId());
    }

    @Transactional(readOnly = true)
    public Optional<UUID> obterFiltroUsuarioParaListagem() {
        Optional<Usuario> usuarioOpt = rbacGuard.getUsuarioAutenticado();
        if (usuarioOpt.isEmpty()) {
            return Optional.empty();
        }
        Usuario usuario = usuarioOpt.get();
        if (deveFiltrarPorVinculo(usuario)) {
            return Optional.of(usuario.getId());
        }
        return Optional.empty();
    }

    @Transactional(readOnly = true)
    public Optional<Set<UUID>> obterIdsEstudantesPermitidosSeRestrito() {
        Optional<UUID> usuarioRestritoOpt = obterFiltroUsuarioParaListagem();
        if (usuarioRestritoOpt.isEmpty()) {
            return Optional.empty();
        }
        Set<UUID> ids = new LinkedHashSet<>(vinculoRepository.findAlunoIdsByUsuarioId(usuarioRestritoOpt.get()));
        return Optional.of(Collections.unmodifiableSet(ids));
    }

    @Transactional(readOnly = true)
    public void validarAcessoAoEstudante(UUID alunoId) {
        validarAcessoAoEstudante(alunoId, null);
    }

    @Transactional(readOnly = true)
    public void validarAcessoAoEstudante(UUID alunoId, Usuario usuarioExplicito) {
        if (alunoId == null) {
            return;
        }
        Usuario usuario = usuarioExplicito != null
                ? usuarioExplicito
                : rbacGuard.getUsuarioAutenticado().orElse(null);

        if (usuario == null || usuario.getId() == null) {
            return;
        }
        if (!deveFiltrarPorVinculo(usuario)) {
            return;
        }
        if (!vinculoRepository.existsByUsuarioIdAndAlunoId(usuario.getId(), alunoId)) {
            throw new AcessoNegadoException(MSG_SEM_VINCULO);
        }
    }
}
