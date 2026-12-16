package com.br.CLAI.repository.support;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * Repositório base com suporte transparente a exclusão lógica (soft delete)
 * para entidades que estendem {@link com.br.CLAI.domain.BaseEntity}.
 */
@NoRepositoryBean
public interface SoftDeleteMongoRepository<T, ID> extends MongoRepository<T, ID> {
}
