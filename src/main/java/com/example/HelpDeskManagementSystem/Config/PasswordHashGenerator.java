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

        String rawPassword = "Admin@123";

        System.out.println(
                "ADMIN PASSWORD HASH: " + passwordEncoder.encode(rawPassword));
    }

}
