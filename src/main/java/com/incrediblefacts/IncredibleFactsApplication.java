package com.incrediblefacts;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class IncredibleFactsApplication {

	// All dates and times (today's fact, scheduled publishing, timestamps
	// shown in the admin portal) use this zone, whatever the server's own
	// clock is set to. Change with the APP_TIME_ZONE environment variable.
	static final String DEFAULT_TIME_ZONE = "Asia/Kolkata";

	public static void main(String[] args) {
		TimeZone.setDefault(TimeZone.getTimeZone(timeZone(System.getenv("APP_TIME_ZONE"))));
		SpringApplication.run(IncredibleFactsApplication.class, args);
	}

	static String timeZone(String configured) {
		if (configured == null || configured.isBlank()) {
			return DEFAULT_TIME_ZONE;
		}
		try {
			return java.time.ZoneId.of(configured.trim()).getId();
		} catch (java.time.DateTimeException e) {
			System.err.println("Unknown APP_TIME_ZONE '" + configured + "', using " + DEFAULT_TIME_ZONE);
			return DEFAULT_TIME_ZONE;
		}
	}
}
