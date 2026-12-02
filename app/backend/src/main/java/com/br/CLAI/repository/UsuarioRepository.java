package com.br.CLAI.repository;

import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByUsername(String username);

    Optional<Usuario> findByUsernameIgnoreCase(String username);

    boolean existsByUsername(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, UUID id);

    boolean existsByCpf(String cpf);

    boolean existsByCpfAndIdNot(String cpf, UUID id);

    boolean existsByRole(Role role);

    List<Usuario> findAllByOrderBySistemaDescNomeAsc();

    List<Usuario> findAllByAcessoAtivoTrueOrderBySistemaDescNomeAsc();

    @Modifying
    @Query("UPDATE Usuario u SET u.tokenVersion = u.tokenVersion + 1, u.acessoAtivo = false WHERE u.id = :id")
    int revogarAcessoPorId(@Param("id") UUID id);
}
