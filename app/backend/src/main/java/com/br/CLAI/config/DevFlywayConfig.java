package com.br.CLAI.config;

import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Em desenvolvimento local, executa {@code flyway.repair()} antes de {@code migrate()}
 * para sincronizar checksums de migrations ajustadas durante o desenvolvimento sem
 * desativar a validação estrita em produção.
 */
@Configuration
@Profile("dev")
public class DevFlywayConfig {

    @Bean
    public FlywayMigrationStrategy devFlywayMigrationStrategy() {
        return flyway -> {
            flyway.repair();
            flyway.migrate();
        };
    }
}
