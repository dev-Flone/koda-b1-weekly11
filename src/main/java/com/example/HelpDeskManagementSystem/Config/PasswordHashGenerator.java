package com.example.HelpDeskManagementSystem.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PasswordHashGenerator implements CommandLineRunner {

    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {

        String adminPassword = "Admin@123";

        System.out.println(
                "ADMIN PASSWORD HASH: " + passwordEncoder.encode(adminPassword));

        String supervisorPasword = "Super@123";

        System.out.println(
                "SUPERVISOR PASSWORD HASH: " + passwordEncoder.encode(supervisorPasword));

        String agentPassword = "Agent@123";

        System.out.println(
                "AGENT PASSWORD HASH: " + passwordEncoder.encode(agentPassword));
    }

}
