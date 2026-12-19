package com.br.CLAI.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mongodb.MongoDBContainer;

/**
 * Container MongoDB singleton (Replica Set nativo) compartilhado por toda a suíte
 * {@code @SpringBootTest} para suportar transações ACID ({@code MongoTransactionManager})
 * sem o custo de subir um container por classe de teste.
 */
@TestConfiguration(proxyBeanMethods = false)
public class MongoTestContainerConfig {

    private static final MongoDBContainer MONGO_CONTAINER = new MongoDBContainer("mongo:7").withReplicaSet();

    static {
        MONGO_CONTAINER.start();
    }

    @Bean
    @ServiceConnection
    MongoDBContainer mongoDBContainer() {
        return MONGO_CONTAINER;
    }
}
