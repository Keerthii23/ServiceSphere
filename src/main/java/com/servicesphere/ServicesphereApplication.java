package com.servicesphere;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ServicesphereApplication {

	public static void main(String[] args) {
		SpringApplication.run(ServicesphereApplication.class, args);
	}

}
