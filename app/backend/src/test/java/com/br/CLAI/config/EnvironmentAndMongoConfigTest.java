package com.br.CLAI.config;

import com.br.CLAI.security.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

import java.lang.reflect.Constructor;
import java.lang.reflect.Parameter;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Configurações por Ambiente, Segredos em PRD e MongoDB (Spring Boot 4)")
class EnvironmentAndMongoConfigTest {

    @Test
    @DisplayName("application.yaml deve configurar UUID standard e desabilitar auto-index-creation")
    void applicationYamlDeveConfigurarMongoUuidEAutoIndexFalse() {
        Properties props = carregarYaml("application.yaml");

        assertEquals("standard", props.getProperty("spring.mongodb.representation.uuid"));
        assertEquals("false", props.getProperty("spring.data.mongodb.auto-index-creation"));
        assertNull(props.getProperty("spring.datasource.driver-class-name"));
        assertNull(props.getProperty("spring.flyway.enabled"));
    }

    @Test
    @DisplayName("application-dev.yaml deve configurar URI padrão local do MongoDB com Replica Set")
    void applicationDevDeveConfigurarUriLocalComReplicaSet() {
        Properties props = carregarYaml("application-dev.yaml");
        String uri = props.getProperty("spring.mongodb.uri");

        assertNotNull(uri);
        assertTrue(uri.contains("SPRING_MONGODB_URI"));
        assertTrue(uri.contains("replicaSet=rs0"));
    }

    @Test
    @DisplayName("application-prd.yaml não deve possuir valores padrão para segredos ou SPRING_MONGODB_URI")
    void applicationPrdNaoDevePossuirDefaultsDeSegredosNemBanco() {
        Properties props = carregarYaml("application-prd.yaml");

        assertEquals("${SPRING_MONGODB_URI}", props.getProperty("spring.mongodb.uri"));
        assertEquals("${JWT_SECRET}", props.getProperty("sigi.security.jwt-secret"));
        assertEquals("${AES_KEY}", props.getProperty("sigi.security.aes-key"));
        assertEquals("${BOOTSTRAP_ADMIN_USERNAME}", props.getProperty("sigi.bootstrap.admin.username"));
        assertEquals("${BOOTSTRAP_ADMIN_PASSWORD}", props.getProperty("sigi.bootstrap.admin.password"));
        assertEquals("${CORS_ALLOWED_ORIGINS}", props.getProperty("sigi.cors.allowed-origins"));
        assertEquals("false", props.getProperty("springdoc.api-docs.enabled"));
        assertEquals("false", props.getProperty("springdoc.swagger-ui.enabled"));
        assertEquals("health", props.getProperty("management.endpoints.web.exposure.include"));
        assertEquals("never", props.getProperty("management.endpoint.health.show-details"));
    }

    @Test
    @DisplayName("SecurityConfig não deve possuir fallback hardcoded de jwt-secret na anotação @Value e deve rejeitar valor vazio")
    void securityConfigNaoDeveTerFallbackHardcodedDeJwtSecret() throws NoSuchMethodException {
        Constructor<SecurityConfig> ctor = SecurityConfig.class.getConstructor(String.class, java.util.List.class);
        Parameter[] params = ctor.getParameters();
        Value valueAnnotation = params[0].getAnnotation(Value.class);

        assertNotNull(valueAnnotation);
        assertEquals("${sigi.security.jwt-secret}", valueAnnotation.value());
        assertThrows(IllegalArgumentException.class, () -> new SecurityConfig("   "));
    }

    private Properties carregarYaml(String resourcePath) {
        YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
        factory.setResources(new ClassPathResource(resourcePath));
        Properties props = factory.getObject();
        assertNotNull(props, "Não foi possível carregar " + resourcePath);
        return props;
    }
}
