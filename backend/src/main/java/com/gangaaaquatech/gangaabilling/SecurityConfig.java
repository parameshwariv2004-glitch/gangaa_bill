package com.gangaaaquatech.gangaabilling;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> {})
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth

                // Public
                .requestMatchers("/api/auth/login", "/error").permitAll()

                // Admin only: create worker accounts
                .requestMatchers("/api/auth/create-worker").hasRole("ADMIN")

                // Products: workers can read (for billing), only admin can change
                .requestMatchers(HttpMethod.GET, "/api/products", "/api/products/**")
                    .hasAnyRole("ADMIN", "WORKER")
                .requestMatchers("/api/products/**").hasRole("ADMIN")

                // Reports: admin only
                .requestMatchers("/invoices/reports/**").hasRole("ADMIN")

                // Invoices: admin only for bill-number tool, edit and delete
                .requestMatchers(HttpMethod.POST, "/invoices/assign-bill-numbers").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/invoices/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/invoices/**").hasRole("ADMIN")

                // Invoices: workers can view, download PDFs, and create bills
                .requestMatchers(HttpMethod.GET, "/invoices", "/invoices/**")
                    .hasAnyRole("ADMIN", "WORKER")
                .requestMatchers(HttpMethod.POST, "/invoices")
                    .hasAnyRole("ADMIN", "WORKER")

                // Anything else under /invoices stays admin only
                .requestMatchers("/invoices/**").hasRole("ADMIN")

                .anyRequest().authenticated()
            )
            .httpBasic(basic -> basic.disable())
            .formLogin(form -> form.disable());

        http.addFilterBefore(
            jwtAuthenticationFilter,
            UsernamePasswordAuthenticationFilter.class
        );

        return http.build();
    }
}