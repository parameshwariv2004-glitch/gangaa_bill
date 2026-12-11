package com.gangaaaquatech.gangaabilling;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminAccountInitializer {

    @Bean
    public CommandLineRunner createAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_PASSWORD:}") String adminPassword) {

        return args -> {
            if (adminPassword == null || adminPassword.isBlank()) {
                System.out.println("ADMIN_PASSWORD not set; skipping admin setup.");
                return;
            }

            String adminEmail = "admin@gangaaaquatech.com";

            User admin = userRepository.findByEmail(adminEmail)
                    .orElseGet(User::new);

            admin.setName("Gangaa Admin");
            admin.setEmail(adminEmail);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRole("ADMIN");

            userRepository.save(admin);

            System.out.println("Admin account ready.");
        };
    }
}