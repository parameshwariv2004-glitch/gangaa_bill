
package com.gangaaaquatech.gangaabilling;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> {})
            .sessionManagement(session ->
                session.sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            .authorizeHttpRequests(auth -> auth

                .requestMatchers("/api/auth/login", "/error").permitAll()

                .requestMatchers("/api/auth/create-worker")
                    .hasRole("ADMIN")

                .requestMatchers(
                    "/api/products/**",
                    "/invoices/reports/**"
                ).hasRole("ADMIN")

                .requestMatchers("/invoices/**")
                    .hasAnyRole("ADMIN", "WORKER")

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
