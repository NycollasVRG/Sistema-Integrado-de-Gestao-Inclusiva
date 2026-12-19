package com.br.CLAI.repository;

import com.br.CLAI.domain.IndicadorReutilizavel;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IndicadorReutilizavelRepository extends SoftDeleteMongoRepository<IndicadorReutilizavel, UUID> {

    @Query("{ 'nome_normalizado': ?0, 'deleted': false }")
    Optional<IndicadorReutilizavel> findByNomeNormalizado(String nomeNormalizado);

    @Query(value = "{ 'nome_normalizado': ?0, 'deleted': false }", exists = true)
    boolean existsByNomeNormalizado(String nomeNormalizado);

    default boolean existsByNomeIgnoreCase(String nome) {
        if (nome == null) return false;
        return existsByNomeNormalizado(nome.trim().toLowerCase(Locale.ROOT));
    }
}
