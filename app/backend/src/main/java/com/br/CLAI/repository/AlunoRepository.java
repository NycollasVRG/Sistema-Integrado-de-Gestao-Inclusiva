package com.br.CLAI.repository;

import com.br.CLAI.domain.Aluno;
import com.br.CLAI.repository.support.SoftDeleteMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AlunoRepository extends SoftDeleteMongoRepository<Aluno, UUID>, AlunoRepositoryCustom {

    @Query("{ 'matricula': ?0, 'deleted': false }")
    Optional<Aluno> findByMatricula(String matricula);

    @Query(value = "{ 'matricula': ?0, 'deleted': false }", exists = true)
    boolean existsByMatricula(String matricula);

    @Query(value = "{ 'matricula': ?0, '_id': { '$ne': ?1 }, 'deleted': false }", exists = true)
    boolean existsByMatriculaAndIdNot(String matricula, UUID id);

    @Query(value = "{ 'cpf': ?0, 'deleted': false }", exists = true)
    boolean existsByCpf(String cpf);

    @Query(value = "{ 'cpf': ?0, '_id': { '$ne': ?1 }, 'deleted': false }", exists = true)
    boolean existsByCpfAndIdNot(String cpf, UUID id);
}
