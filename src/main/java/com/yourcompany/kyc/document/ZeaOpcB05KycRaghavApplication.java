package com.yourcompany.kyc.document;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@EnableAsync
@EnableTransactionManagement
@EntityScan(basePackages = "com.yourcompany.kyc.document.entity")
@EnableJpaRepositories(basePackages = "com.yourcompany.kyc.document.repository")
public class ZeaOpcB05KycRaghavApplication {

	public static void main(String[] args) {
		SpringApplication.run(ZeaOpcB05KycRaghavApplication.class, args);
	}

}
