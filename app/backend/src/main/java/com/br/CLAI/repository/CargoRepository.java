package com.br.CLAI.repository;

import com.br.CLAI.domain.Cargo;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CargoRepository extends SoftDeleteMongoRepository<Cargo, UUID> {

    @Query(value = "{ 'deleted': false }", sort = "{ 'sistema': -1, 'nome': 1 }")
    List<Cargo> findAllByOrderBySistemaDescNomeAsc();

    @Query(value = "{ 'ativo': true, 'deleted': false }", sort = "{ 'sistema': -1, 'nome': 1 }")
    List<Cargo> findAllByAtivoTrueOrderBySistemaDescNomeAsc();

    @Query("{ 'codigo_normalizado': ?0, 'deleted': false }")
    Optional<Cargo> findByCodigoNormalizado(String codigoNormalizado);

    @Query(value = "{ 'codigo_normalizado': ?0, 'deleted': false }", exists = true)
    boolean existsByCodigoNormalizado(String codigoNormalizado);

    @Query(value = "{ 'codigo_normalizado': ?0, '_id': { '$ne': ?1 }, 'deleted': false }", exists = true)
    boolean existsByCodigoNormalizadoAndIdNot(String codigoNormalizado, UUID id);

    default Optional<Cargo> findByCodigoIgnoreCase(String codigo) {
        if (codigo == null) return Optional.empty();
        return findByCodigoNormalizado(codigo.trim().toUpperCase(Locale.ROOT));
    }

    default boolean existsByCodigoIgnoreCase(String codigo) {
        if (codigo == null) return false;
        return existsByCodigoNormalizado(codigo.trim().toUpperCase(Locale.ROOT));
    }

    default boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, UUID id) {
        if (codigo == null) return false;
        return existsByCodigoNormalizadoAndIdNot(codigo.trim().toUpperCase(Locale.ROOT), id);
    }
}
