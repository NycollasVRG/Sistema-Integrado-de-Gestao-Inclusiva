package com.br.CLAI;

import com.br.CLAI.repository.support.SoftDeleteMongoRepositoryImpl;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableMongoAuditing
@EnableMongoRepositories(
		basePackages = "com.br.CLAI.repository",
		repositoryBaseClass = SoftDeleteMongoRepositoryImpl.class
)
@EnableScheduling
@EnableAspectJAutoProxy
public class ClaiApplication {

	public static void main(String[] args) {
		SpringApplication.run(ClaiApplication.class, args);
	}

}
