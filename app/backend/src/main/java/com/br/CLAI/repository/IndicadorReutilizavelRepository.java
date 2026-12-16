package com.br.CLAI.repository;

import com.br.CLAI.domain.IndicadorReutilizavel;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface IndicadorReutilizavelRepository extends SoftDeleteMongoRepository<IndicadorReutilizavel, UUID> {
}
