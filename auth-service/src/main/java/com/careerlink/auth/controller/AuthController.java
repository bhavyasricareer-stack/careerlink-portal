package com.careerlink.auth.controller;

import com.careerlink.auth.model.UserAccount;
import com.careerlink.auth.repository.UserRepository;
import com.careerlink.auth.service.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Authentication controller handling user registration, login, and JWT issuance.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Set<String> VALID_ROLES = Set.of("JOB_SEEKER", "RECRUITER");

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(UserRepository users, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        String name = body.getOrDefault("name", "").trim();
        String email = body.getOrDefault("email", "").trim().toLowerCase(Locale.ROOT);
        String password = body.getOrDefault("password", "");
        String role = body.getOrDefault("role", "JOB_SEEKER").trim().toUpperCase(Locale.ROOT);

        if (name.isBlank() || email.isBlank() || !email.contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid name and email are required");
        }
        if (password.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
        }
        if (!VALID_ROLES.contains(role)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Role must be JOB_SEEKER or RECRUITER");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        UserAccount user = new UserAccount();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);

        UserAccount saved = users.save(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(authResponse(saved));
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        String email = body.getOrDefault("email", "").trim().toLowerCase(Locale.ROOT);
        String password = body.getOrDefault("password", "");

        UserAccount user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        return authResponse(user);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "auth-service");
    }

    private Map<String, Object> authResponse(UserAccount user) {
        return Map.of(
                "token", jwtUtil.generateToken(user.getEmail(), user.getRole()),
                "email", user.getEmail(),
                "name", user.getName(),
                "role", user.getRole()
        );
    }
}
