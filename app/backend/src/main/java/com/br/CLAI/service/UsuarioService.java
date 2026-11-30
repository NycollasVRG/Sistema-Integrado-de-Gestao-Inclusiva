package com.br.CLAI.service;

import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.NivelRestricao;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.dto.request.UsuarioRequestDTO;
import com.br.CLAI.dto.request.UsuarioUpdateDTO;
import com.br.CLAI.dto.response.UsuarioResponseDTO;
import com.br.CLAI.exception.ConflitoException;
import com.br.CLAI.exception.NaoEncontradoException;
import com.br.CLAI.exception.RegraDeNegocioException;
import com.br.CLAI.repository.UsuarioRepository;
import com.br.CLAI.security.RbacGuard;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final RbacGuard rbacGuard;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this(usuarioRepository, new BCryptPasswordEncoder(), null);
    }

    @Autowired
    public UsuarioService(UsuarioRepository usuarioRepository,
                          PasswordEncoder passwordEncoder,
                          RbacGuard rbacGuard) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.rbacGuard = rbacGuard;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> listar(Boolean apenasAtivos, String busca) {
        List<Usuario> usuarios = Boolean.TRUE.equals(apenasAtivos)
                ? usuarioRepository.findAllByAcessoAtivoTrueOrderBySistemaDescNomeAsc()
                : usuarioRepository.findAllByOrderBySistemaDescNomeAsc();

        String termo = (busca != null) ? busca.trim().toLowerCase(Locale.ROOT) : "";
        return usuarios.stream()
                .filter(usuario -> termo.isEmpty() || correspondeBusca(usuario, termo))
                .map(UsuarioResponseDTO::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO buscarPorId(UUID id) {
        return UsuarioResponseDTO.fromEntity(buscarEntidadePorId(id));
    }

    @Transactional
    public UsuarioResponseDTO criar(UsuarioRequestDTO dto) {
        Usuario gestor = gestorAutenticado();
        String emailNormalizado = normalizarEmail(dto.email());

        validarPerfisPermitidos(gestor, null, dto.role(), dto.nivelRestricao(), dto.autorizacaoSaude());

        if (usuarioRepository.existsByEmailIgnoreCase(emailNormalizado)) {
            throw new ConflitoException("Já existe um usuário cadastrado com o e-mail: " + emailNormalizado);
        }

        Usuario usuario = new Usuario(
                dto.nome().trim(),
                emailNormalizado,
                passwordEncoder.encode(dto.senha()),
                dto.role(),
                dto.nivelRestricao(),
                Boolean.TRUE.equals(dto.autorizacaoSaude())
        );
        usuario.setAcessoAtivo(dto.acessoAtivo() != null ? dto.acessoAtivo() : Boolean.TRUE);
        usuario.setSistema(Boolean.FALSE);

        return UsuarioResponseDTO.fromEntity(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponseDTO atualizar(UUID id, UsuarioUpdateDTO dto) {
        Usuario usuario = buscarEntidadePorId(id);
        Usuario gestor = gestorAutenticado();
        validarGestorPodeGerenciar(gestor, usuario);

        String emailNormalizado = normalizarEmail(dto.email());
        if (Boolean.TRUE.equals(usuario.getSistema())
                && !emailNormalizado.equalsIgnoreCase(usuario.getEmail())) {
            throw new RegraDeNegocioException(
                    "Não é permitido alterar o e-mail identificador de um usuário estrutural do sistema."
            );
        }
        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(emailNormalizado, id)) {
            throw new ConflitoException("Já existe outro usuário cadastrado com o e-mail: " + emailNormalizado);
        }

        validarPerfisPermitidos(gestor, usuario, dto.role(), dto.nivelRestricao(), dto.autorizacaoSaude());

        boolean permissoesAlteradas = usuario.getRole() != dto.role()
                || usuario.getNivelRestricao() != dto.nivelRestricao()
                || !Boolean.TRUE.equals(usuario.getAutorizacaoSaude())
                        && Boolean.TRUE.equals(dto.autorizacaoSaude());

        usuario.setNome(dto.nome().trim());
        usuario.setEmail(emailNormalizado);
        usuario.setRole(dto.role());
        usuario.setNivelRestricao(dto.nivelRestricao());
        usuario.setAutorizacaoSaude(Boolean.TRUE.equals(dto.autorizacaoSaude()));
        if (dto.acessoAtivo() != null) {
            if (Boolean.FALSE.equals(dto.acessoAtivo())) {
                validarNaoPodeRevogar(gestor, usuario);
                usuario.incrementarTokenVersion();
            }
            usuario.setAcessoAtivo(dto.acessoAtivo());
        }

        String novaSenha = dto.senha();
        if (novaSenha != null && !novaSenha.isBlank()) {
            usuario.setSenha(passwordEncoder.encode(novaSenha));
            usuario.incrementarTokenVersion();
        } else if (permissoesAlteradas) {
            usuario.incrementarTokenVersion();
        }

        return UsuarioResponseDTO.fromEntity(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponseDTO alterarStatus(UUID id, Boolean acessoAtivo) {
        Usuario usuario = buscarEntidadePorId(id);
        Usuario gestor = gestorAutenticado();
        validarGestorPodeGerenciar(gestor, usuario);

        if (Boolean.FALSE.equals(acessoAtivo)) {
            if (Boolean.TRUE.equals(usuario.getSistema())) {
                throw new RegraDeNegocioException(
                        "Não é permitido desativar um usuário estrutural do sistema."
                );
            }
            validarNaoPodeRevogar(gestor, usuario);
            usuario.incrementarTokenVersion();
        }

        usuario.setAcessoAtivo(Boolean.TRUE.equals(acessoAtivo));
        return UsuarioResponseDTO.fromEntity(usuarioRepository.save(usuario));
    }

    @Transactional
    public void excluir(UUID id) {
        Usuario usuario = buscarEntidadePorId(id);
        Usuario gestor = gestorAutenticado();
        validarGestorPodeGerenciar(gestor, usuario);

        if (Boolean.TRUE.equals(usuario.getSistema())) {
            throw new RegraDeNegocioException(
                    "Não é permitido excluir um usuário estrutural do sistema."
            );
        }
        validarNaoPodeRevogar(gestor, usuario);
        usuarioRepository.delete(usuario);
    }

    private Usuario buscarEntidadePorId(UUID id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado com o ID: " + id));
    }

    private Usuario gestorAutenticado() {
        return (rbacGuard != null) ? rbacGuard.exigirUsuarioAutenticado() : null;
    }

    private boolean ehAdmin(Usuario gestor) {
        return gestor != null && gestor.getRole() == Role.ADMIN;
    }

    private void validarGestorPodeGerenciar(Usuario gestor, Usuario alvo) {
        if (ehAdmin(gestor)) {
            return;
        }
        if (gestor != null) {
            if (alvo.getRole() == Role.ADMIN) {
                throw new RegraDeNegocioException(
                        "Coordenadores não podem gerenciar usuários com perfil de administrador."
                );
            }
            if (gestor.getId() != null && gestor.getId().equals(alvo.getId())) {
                throw new RegraDeNegocioException("Não é permitido gerenciar o próprio usuário.");
            }
        }
    }

    private void validarNaoPodeRevogar(Usuario gestor, Usuario alvo) {
        if (gestor != null && gestor.getId() != null && gestor.getId().equals(alvo.getId())) {
            throw new RegraDeNegocioException("Não é permitido revogar ou excluir o próprio acesso.");
        }
    }

    private void validarPerfisPermitidos(Usuario gestor, Usuario alvo, Role role,
                                         NivelRestricao nivel, Boolean autorizacaoSaude) {
        if (ehAdmin(gestor)) {
            return;
        }
        if (role == Role.ADMIN) {
            throw new RegraDeNegocioException("Coordenadores não podem atribuir o perfil de administrador.");
        }
        if (nivel == NivelRestricao.SUPER_RESTRICAO
                && (alvo == null || alvo.getNivelRestricao() != NivelRestricao.SUPER_RESTRICAO)) {
            throw new RegraDeNegocioException(
                    "Coordenadores não podem conceder o nível de restrição SUPER_RESTRICAO."
            );
        }
        if (Boolean.TRUE.equals(autorizacaoSaude)
                && (alvo == null || !Boolean.TRUE.equals(alvo.getAutorizacaoSaude()))) {
            throw new RegraDeNegocioException(
                    "Coordenadores não podem conceder autorização de acesso à saúde."
            );
        }
    }

    private String normalizarEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new RegraDeNegocioException("O e-mail do usuário é obrigatório.");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private boolean correspondeBusca(Usuario usuario, String termo) {
        return (usuario.getNome() != null && usuario.getNome().toLowerCase(Locale.ROOT).contains(termo))
                || (usuario.getEmail() != null && usuario.getEmail().toLowerCase(Locale.ROOT).contains(termo));
    }
}
