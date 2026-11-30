package com.br.CLAI.service;

import com.br.CLAI.domain.Usuario;
import com.br.CLAI.dto.response.UsuarioAdminResponseDTO;
import com.br.CLAI.dto.response.UsuarioRevogadoResponseDTO;
import com.br.CLAI.exception.NaoEncontradoException;
import com.br.CLAI.exception.RegraDeNegocioException;
import com.br.CLAI.repository.UsuarioRepository;
import com.br.CLAI.security.RbacGuard;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class UsuarioAdminService {

    private final UsuarioRepository usuarioRepository;
    private final RbacGuard rbacGuard;

    public UsuarioAdminService(UsuarioRepository usuarioRepository) {
        this(usuarioRepository, new RbacGuard());
    }

    @Autowired
    public UsuarioAdminService(UsuarioRepository usuarioRepository, RbacGuard rbacGuard) {
        this.usuarioRepository = usuarioRepository;
        this.rbacGuard = rbacGuard != null ? rbacGuard : new RbacGuard();
    }

    @Transactional(readOnly = true)
    public List<UsuarioAdminResponseDTO> listarTodos() {
        return usuarioRepository.findAll().stream()
                .sorted((u1, u2) -> {
                    if (u1.getNome() == null) return 1;
                    if (u2.getNome() == null) return -1;
                    return u1.getNome().compareToIgnoreCase(u2.getNome());
                })
                .map(UsuarioAdminResponseDTO::fromEntity)
                .toList();
    }

    @Transactional
    public UsuarioRevogadoResponseDTO revogarAcesso(UUID id) {
        UUID usuarioAtualId = rbacGuard.getUsuarioAutenticado()
                .map(Usuario::getId)
                .orElse(null);
        if (usuarioAtualId != null && usuarioAtualId.equals(id)) {
            throw new RegraDeNegocioException(
                    "Não é permitido revogar o próprio acesso administrativo."
            );
        }

        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado com o ID: " + id));

        usuario.setAcessoAtivo(false);
        usuario.incrementarTokenVersion();
        Usuario atualizado = usuarioRepository.save(usuario);

        return new UsuarioRevogadoResponseDTO(
                atualizado.getId(),
                atualizado.getUsername(),
                atualizado.getNome(),
                atualizado.getAcessoAtivo(),
                atualizado.getTokenVersion(),
                "Acesso revogado com sucesso. Todas as sessões e tokens JWT anteriores foram invalidados imediatamente."
        );
    }
}
