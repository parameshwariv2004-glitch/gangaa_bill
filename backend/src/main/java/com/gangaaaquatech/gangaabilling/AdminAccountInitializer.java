
package com.gangaaaquatech.gangaabilling;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminAccountInitializer {

    @Bean
    public CommandLineRunner createAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            String adminEmail = "admin@gangaaaquatech.com";

            if (!userRepository.existsByEmail(adminEmail)) {

                User admin = new User();

                admin.setName("Gangaa Admin");
                admin.setEmail(adminEmail);

                admin.setPassword(
                    passwordEncoder.encode("ChangeMe@123")
                );

                admin.setRole("ADMIN");

                userRepository.save(admin);

                System.out.println("Admin account created successfully!");
            }
        };
    }
}
