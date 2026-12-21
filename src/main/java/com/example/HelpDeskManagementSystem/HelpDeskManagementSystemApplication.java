package com.example.HelpDeskManagementSystem;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.example.HelpDeskManagementSystem.config.JwtProperties;

@SpringBootApplication
@EnableConfigurationProperties(JwtProperties.class)
@ConfigurationPropertiesScan
public class HelpDeskManagementSystemApplication {

	public static void main(String[] args) {
		SpringApplication.run(HelpDeskManagementSystemApplication.class, args);
	}

}
