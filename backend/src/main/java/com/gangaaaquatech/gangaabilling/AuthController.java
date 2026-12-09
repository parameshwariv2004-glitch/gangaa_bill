
package com.gangaaaquatech.gangaabilling;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // Admin creates Worker account
    @PostMapping("/create-worker")
    public ResponseEntity<AuthResponse> createWorker(
            @RequestBody RegisterRequest request) {

        return ResponseEntity.ok(
                authService.createWorker(request)
        );
    }

    // Admin and Worker login
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @RequestBody LoginRequest request) {

        return ResponseEntity.ok(
                authService.login(request)
        );
    }
}
    