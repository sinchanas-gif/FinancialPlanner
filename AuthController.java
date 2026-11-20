
package com.finance.financialplanner;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> data) {

        String name = data.get("name");
        String email = data.get("email");
        String password = data.get("password");

        if (name == null || email == null || password == null ||
            name.isBlank() || email.isBlank() || password.length() < 8) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Please enter valid details. Password must be at least 8 characters."));
        }

        if (userRepository.existsByEmail(email)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email already registered!"));
        }

        User user = new User(
                name,
                email,
                passwordEncoder.encode(password)
        );

        userRepository.save(user);

        return ResponseEntity.ok(
                Map.of("message", "Registration successful!")
        );
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> data) {

        String email = data.get("email");
        String password = data.get("password");

        if (email == null || password == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email and password are required."));
        }

        return userRepository.findByEmail(email)
                .filter(user -> passwordEncoder.matches(
                        password, user.getPassword()))
                .map(user -> ResponseEntity.ok(
                        Map.of("message", "Login successful!")
                ))
                .orElseGet(() -> ResponseEntity.status(401)
                        .body(Map.of("message", "Invalid email or password.")));
    }
}
