package dev.companyllm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CompanyLlmApplication {

	public static void main(String[] args) {
		SpringApplication.run(CompanyLlmApplication.class, args);
	}

}
