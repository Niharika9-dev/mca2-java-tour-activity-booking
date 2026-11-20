package com.hcl.j11;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TourBookingBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(TourBookingBackendApplication.class, args);
	}

}
