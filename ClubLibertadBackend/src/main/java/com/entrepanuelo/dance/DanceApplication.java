package com.entrepanuelo.dance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DanceApplication {

	public static void main(String[] args) {
		SpringApplication.run(DanceApplication.class, args);
	}

}
