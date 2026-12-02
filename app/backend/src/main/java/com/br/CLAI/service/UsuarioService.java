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
import com.br.CLAI.util.CpfUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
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
        String username = gerarUsernameUnico(dto.nome(), dto.role());
        String cpfNormalizado = CpfUtils.normalizar(dto.cpf());

        if (cpfNormalizado != null && usuarioRepository.existsByCpf(cpfNormalizado)) {
            throw new ConflitoException("Já existe um usuário cadastrado com o CPF informado.");
        }

        validarPerfisPermitidos(gestor, null, dto.role(), dto.nivelRestricao(), dto.autorizacaoSaude());

        Usuario usuario = new Usuario(
                dto.nome().trim(),
                username,
                passwordEncoder.encode(dto.senha()),
                dto.role(),
                dto.nivelRestricao(),
                Boolean.TRUE.equals(dto.autorizacaoSaude())
        );
        usuario.setCpf(cpfNormalizado);
        usuario.setAcessoAtivo(dto.acessoAtivo() != null ? dto.acessoAtivo() : Boolean.TRUE);
        usuario.setSistema(Boolean.FALSE);

        return UsuarioResponseDTO.fromEntity(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponseDTO atualizar(UUID id, UsuarioUpdateDTO dto) {
        Usuario usuario = buscarEntidadePorId(id);
        Usuario gestor = gestorAutenticado();
        validarGestorPodeGerenciar(gestor, usuario);

        String cpfNormalizado = CpfUtils.normalizar(dto.cpf());
        if (cpfNormalizado != null && usuarioRepository.existsByCpfAndIdNot(cpfNormalizado, id)) {
            throw new ConflitoException("Já existe um usuário cadastrado com o CPF informado.");
        }

        validarPerfisPermitidos(gestor, usuario, dto.role(), dto.nivelRestricao(), dto.autorizacaoSaude());

        boolean permissoesAlteradas = usuario.getRole() != dto.role()
                || usuario.getNivelRestricao() != dto.nivelRestricao()
                || !Boolean.TRUE.equals(usuario.getAutorizacaoSaude())
                        && Boolean.TRUE.equals(dto.autorizacaoSaude());

        usuario.setNome(dto.nome().trim());
        usuario.setCpf(cpfNormalizado);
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

    private String gerarUsernameUnico(String nome, Role role) {
        String base = gerarUsername(nome, role);
        if (!usuarioRepository.existsByUsernameIgnoreCase(base)) {
            return base;
        }
        for (int sequencia = 2; sequencia <= 999; sequencia++) {
            String candidato = base + "." + sequencia;
            if (!usuarioRepository.existsByUsernameIgnoreCase(candidato)) {
                return candidato;
            }
        }
        throw new ConflitoException("Não foi possível gerar um username único para o usuário.");
    }

    private String gerarUsername(String nome, Role role) {
        if (nome == null || nome.isBlank()) {
            throw new RegraDeNegocioException("O nome do usuário é obrigatório.");
        }
        if (role == null) {
            throw new RegraDeNegocioException("O perfil de acesso é obrigatório.");
        }
        String nomeNormalizado = Normalizer.normalize(nome, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", ".")
                .replaceAll("\\.+", ".")
                .replaceAll("^\\.|\\.$", "");
        if (nomeNormalizado.isBlank()) {
            nomeNormalizado = "usuario";
        }
        String roleNormalizado = role.name().toLowerCase(Locale.ROOT);
        return nomeNormalizado + "." + roleNormalizado;
    }

    private boolean correspondeBusca(Usuario usuario, String termo) {
        String digitosTermo = CpfUtils.normalizar(termo);
        boolean correspondeCpf = digitosTermo != null
                && usuario.getCpf() != null
                && usuario.getCpf().contains(digitosTermo);
        return (usuario.getNome() != null && usuario.getNome().toLowerCase(Locale.ROOT).contains(termo))
                || (usuario.getUsername() != null && usuario.getUsername().toLowerCase(Locale.ROOT).contains(termo))
                || correspondeCpf;
    }
}
