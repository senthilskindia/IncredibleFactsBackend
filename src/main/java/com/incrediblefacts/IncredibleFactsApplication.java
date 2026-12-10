package com.incrediblefacts;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class IncredibleFactsApplication {

	public static void main(String[] args) {
		SpringApplication.run(IncredibleFactsApplication.class, args);
	}
}
