package com.br.CLAI.repository;

import com.br.CLAI.domain.Usuario;
import com.br.CLAI.domain.enums.Role;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UsuarioRepository extends SoftDeleteMongoRepository<Usuario, UUID>, UsuarioRepositoryCustom {

    @Query("{ 'username': ?0, 'deleted': false }")
    Optional<Usuario> findByUsername(String username);

    @Query("{ 'username_normalizado': ?0, 'deleted': false }")
    Optional<Usuario> findByUsernameNormalizado(String usernameNormalizado);

    @Query(value = "{ 'username': ?0, 'deleted': false }", exists = true)
    boolean existsByUsername(String username);

    @Query(value = "{ 'username_normalizado': ?0, 'deleted': false }", exists = true)
    boolean existsByUsernameNormalizado(String usernameNormalizado);

    @Query(value = "{ 'username_normalizado': ?0, '_id': { '$ne': ?1 }, 'deleted': false }", exists = true)
    boolean existsByUsernameNormalizadoAndIdNot(String usernameNormalizado, UUID id);

    @Query(value = "{ 'cpf': ?0, 'deleted': false }", exists = true)
    boolean existsByCpf(String cpf);

    @Query(value = "{ 'cpf': ?0, '_id': { '$ne': ?1 }, 'deleted': false }", exists = true)
    boolean existsByCpfAndIdNot(String cpf, UUID id);

    @Query(value = "{ 'role': ?0, 'deleted': false }", exists = true)
    boolean existsByRole(Role role);

    @Query(value = "{ 'deleted': false }", sort = "{ 'sistema': -1, 'nome': 1 }")
    List<Usuario> findAllByOrderBySistemaDescNomeAsc();

    @Query(value = "{ 'acesso_ativo': true, 'deleted': false }", sort = "{ 'sistema': -1, 'nome': 1 }")
    List<Usuario> findAllByAcessoAtivoTrueOrderBySistemaDescNomeAsc();

    default Optional<Usuario> findByUsernameIgnoreCase(String username) {
        if (username == null) return Optional.empty();
        return findByUsernameNormalizado(username.trim().toLowerCase(Locale.ROOT));
    }

    default boolean existsByUsernameIgnoreCase(String username) {
        if (username == null) return false;
        return existsByUsernameNormalizado(username.trim().toLowerCase(Locale.ROOT));
    }

    default boolean existsByUsernameIgnoreCaseAndIdNot(String username, UUID id) {
        if (username == null) return false;
        return existsByUsernameNormalizadoAndIdNot(username.trim().toLowerCase(Locale.ROOT), id);
    }
}
