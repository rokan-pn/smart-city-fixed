package com.smartcity.platform.controller;

import com.smartcity.platform.dto.LoginRequest;
import com.smartcity.platform.dto.RegisterRequest;
import com.smartcity.platform.model.Role;
import com.smartcity.platform.model.User;
import com.smartcity.platform.repository.UserRepository;
import com.smartcity.platform.security.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired private AuthenticationManager authenticationManager;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtUtils jwtUtils;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getEmail(), loginRequest.getPassword())
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
            String jwt = jwtUtils.generateJwtToken(authentication);
            User user = userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

            Map<String, Object> response = new HashMap<>();
            response.put("token", jwt);
            response.put("id", user.getId());
            response.put("name", user.getName());
            response.put("email", user.getEmail());
            response.put("role", user.getRole());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("message", "ئیمەیڵ یان پاسۆرد هەڵەیە"));
        }
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest req) {
        return handleReg(req.getName(), req.getEmail(), req.getPassword(), req.getRole());
    }

    // /signup - used by frontend JavaScript
    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody Map<String, String> req) {
        Role role;
        try { role = Role.valueOf(req.getOrDefault("role", "CITIZEN").toUpperCase()); }
        catch (Exception e) { role = Role.CITIZEN; }
        return handleReg(req.get("name"), req.get("email"), req.get("password"), role);
    }

    private ResponseEntity<?> handleReg(String name, String email, String password, Role role) {
        try {
            if (email == null || email.isBlank())
                return ResponseEntity.badRequest().body(Map.of("message", "ئیمەیڵ پێویستە"));
            if (userRepository.existsByEmail(email))
                return ResponseEntity.badRequest().body(Map.of("message", "ئەم ئیمەیڵە پێشتر تۆمارکراوە"));
            if (role == Role.SUPER_ADMIN) role = Role.CITIZEN;

            User user = new User();
            user.setName(name); user.setEmail(email);
            user.setPassword(passwordEncoder.encode(password)); user.setRole(role);
            userRepository.save(user);
            return ResponseEntity.ok(Map.of("message", "تۆمارکردن سەرکەوتوو بوو!"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", "تۆمارکردن شکستی هێنا: " + e.getMessage()));
        }
    }
}
