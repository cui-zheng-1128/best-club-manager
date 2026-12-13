package com.bestclubmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Application entry point for the Best Club Manager REST API.
 */
@SpringBootApplication
public class BestClubManagerApplication {

	/**
	 * Creates the application entry point.
	 */
	public BestClubManagerApplication() {
	}

	/**
	 * Starts the Spring Boot application.
	 *
	 * @param args the command-line arguments passed to the application
	 */
	public static void main(String[] args) {
		SpringApplication.run(BestClubManagerApplication.class, args);
	}
}
