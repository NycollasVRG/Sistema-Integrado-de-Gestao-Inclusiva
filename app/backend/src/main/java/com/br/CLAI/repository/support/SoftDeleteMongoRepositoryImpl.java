package com.br.CLAI.repository.support;

import com.br.CLAI.domain.BaseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.data.mongodb.repository.query.MongoEntityInformation;
import org.springframework.data.mongodb.repository.support.SimpleMongoRepository;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.util.Assert;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Implementação base dos repositórios MongoDB que substitui o {@code @SoftDelete} do Hibernate 6:
 * <ul>
 *     <li>Filtra automaticamente {@code deleted = false} em todas as operações CRUD padrão;</li>
 *     <li>Converte operações {@code delete*} em atualização lógica ({@code deleted = true}).</li>
 * </ul>
 */
public class SoftDeleteMongoRepositoryImpl<T, ID>
        extends SimpleMongoRepository<T, ID>
        implements SoftDeleteMongoRepository<T, ID> {

    private static final String FIELD_ID = "_id";
    private static final String FIELD_DELETED = "deleted";
    private static final String FIELD_ATUALIZADO_EM = "atualizado_em";
    private static final String FIELD_ATUALIZADO_POR = "atualizado_por";

    private final MongoEntityInformation<T, ID> entityInformation;
    private final MongoOperations mongoOperations;
    private final boolean softDeletable;

    public SoftDeleteMongoRepositoryImpl(
            MongoEntityInformation<T, ID> metadata,
            MongoOperations mongoOperations
    ) {
        super(metadata, mongoOperations);
        this.entityInformation = metadata;
        this.mongoOperations = mongoOperations;
        this.softDeletable = BaseEntity.class.isAssignableFrom(metadata.getJavaType());
    }

    private Query notDeletedQuery() {
        return Query.query(Criteria.where(FIELD_DELETED).is(false));
    }

    @Override
    public Optional<T> findById(ID id) {
        Assert.notNull(id, "The given id must not be null");
        if (!softDeletable) {
            return super.findById(id);
        }
        Query query = Query.query(Criteria.where(FIELD_ID).is(id).and(FIELD_DELETED).is(false));
        return Optional.ofNullable(
                mongoOperations.findOne(query, entityInformation.getJavaType(), entityInformation.getCollectionName())
        );
    }

    @Override
    public boolean existsById(ID id) {
        Assert.notNull(id, "The given id must not be null");
        if (!softDeletable) {
            return super.existsById(id);
        }
        Query query = Query.query(Criteria.where(FIELD_ID).is(id).and(FIELD_DELETED).is(false));
        return mongoOperations.exists(query, entityInformation.getJavaType(), entityInformation.getCollectionName());
    }

    @Override
    public List<T> findAll() {
        if (!softDeletable) {
            return super.findAll();
        }
        return mongoOperations.find(notDeletedQuery(), entityInformation.getJavaType(), entityInformation.getCollectionName());
    }

    @Override
    public List<T> findAll(Sort sort) {
        Assert.notNull(sort, "Sort must not be null");
        if (!softDeletable) {
            return super.findAll(sort);
        }
        return mongoOperations.find(
                notDeletedQuery().with(sort),
                entityInformation.getJavaType(),
                entityInformation.getCollectionName()
        );
    }

    @Override
    public Page<T> findAll(Pageable pageable) {
        Assert.notNull(pageable, "Pageable must not be null");
        if (!softDeletable) {
            return super.findAll(pageable);
        }
        Query countQuery = notDeletedQuery();
        Query findQuery = notDeletedQuery().with(pageable);
        List<T> content = mongoOperations.find(findQuery, entityInformation.getJavaType(), entityInformation.getCollectionName());
        return PageableExecutionUtils.getPage(
                content,
                pageable,
                () -> mongoOperations.count(countQuery, entityInformation.getJavaType(), entityInformation.getCollectionName())
        );
    }

    @Override
    public List<T> findAllById(Iterable<ID> ids) {
        Assert.notNull(ids, "The given Iterable of Id's must not be null");
        if (!softDeletable) {
            return super.findAllById(ids);
        }
        List<ID> idList = new ArrayList<>();
        ids.forEach(idList::add);
        if (idList.isEmpty()) {
            return Collections.emptyList();
        }
        Query query = Query.query(Criteria.where(FIELD_ID).in(idList).and(FIELD_DELETED).is(false));
        return mongoOperations.find(query, entityInformation.getJavaType(), entityInformation.getCollectionName());
    }

    @Override
    public long count() {
        if (!softDeletable) {
            return super.count();
        }
        return mongoOperations.count(notDeletedQuery(), entityInformation.getJavaType(), entityInformation.getCollectionName());
    }

    @Override
    public void deleteById(ID id) {
        Assert.notNull(id, "The given id must not be null");
        if (!softDeletable) {
            super.deleteById(id);
            return;
        }
        Query query = Query.query(Criteria.where(FIELD_ID).is(id).and(FIELD_DELETED).is(false));
        Update update = new Update()
                .set(FIELD_DELETED, true)
                .set(FIELD_ATUALIZADO_EM, LocalDateTime.now());
        mongoOperations.updateFirst(query, update, entityInformation.getJavaType(), entityInformation.getCollectionName());
    }

    @Override
    public void delete(T entity) {
        Assert.notNull(entity, "The given entity must not be null");
        if (!softDeletable) {
            super.delete(entity);
            return;
        }
        ID id = entityInformation.getId(entity);
        if (id == null) {
            return;
        }
        LocalDateTime agora = LocalDateTime.now();
        Update update = new Update()
                .set(FIELD_DELETED, true)
                .set(FIELD_ATUALIZADO_EM, agora);
        if (entity instanceof BaseEntity baseEntity) {
            baseEntity.setDeleted(true);
            baseEntity.setAtualizadoEm(agora);
            if (baseEntity.getAtualizadoPor() != null) {
                update.set(FIELD_ATUALIZADO_POR, baseEntity.getAtualizadoPor());
            }
        }
        Query query = Query.query(Criteria.where(FIELD_ID).is(id).and(FIELD_DELETED).is(false));
        mongoOperations.updateFirst(query, update, entityInformation.getJavaType(), entityInformation.getCollectionName());
    }

    @Override
    public void deleteAllById(Iterable<? extends ID> ids) {
        Assert.notNull(ids, "The given Iterable of Id's must not be null");
        if (!softDeletable) {
            super.deleteAllById(ids);
            return;
        }
        List<ID> idList = new ArrayList<>();
        ids.forEach(idList::add);
        if (idList.isEmpty()) {
            return;
        }
        Query query = Query.query(Criteria.where(FIELD_ID).in(idList).and(FIELD_DELETED).is(false));
        Update update = new Update()
                .set(FIELD_DELETED, true)
                .set(FIELD_ATUALIZADO_EM, LocalDateTime.now());
        mongoOperations.updateMulti(query, update, entityInformation.getJavaType(), entityInformation.getCollectionName());
    }

    @Override
    public void deleteAll(Iterable<? extends T> entities) {
        Assert.notNull(entities, "The given Iterable of entities must not be null");
        if (!softDeletable) {
            super.deleteAll(entities);
            return;
        }
        entities.forEach(this::delete);
    }

    @Override
    public void deleteAll() {
        if (!softDeletable) {
            super.deleteAll();
            return;
        }
        Update update = new Update()
                .set(FIELD_DELETED, true)
                .set(FIELD_ATUALIZADO_EM, LocalDateTime.now());
        mongoOperations.updateMulti(notDeletedQuery(), update, entityInformation.getJavaType(), entityInformation.getCollectionName());
    }
}
