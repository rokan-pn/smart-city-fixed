package com.smartcity.platform.service;

import com.smartcity.platform.model.Role;
import com.smartcity.platform.model.User;
import com.smartcity.platform.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service Layer بۆ بەڕێوەبردنی کاربەران
 */
@Service
@Transactional
public class UserService {

    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    public User register(String name, String email, String password, Role role) {
        if (email == null || email.isBlank())
            throw new IllegalArgumentException("ئیمەیڵ پێویستە");
        if (userRepository.existsByEmail(email))
            throw new IllegalArgumentException("ئەم ئیمەیڵە پێشتر تۆمارکراوە");
        if (role == Role.SUPER_ADMIN)
            role = Role.CITIZEN; // سڕانەوەی ڕێگادان بۆ تۆمارکردنی SUPER_ADMIN

        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getEmployees() {
        return userRepository.findAll().stream()
            .filter(u -> u.getRole() == Role.EMPLOYEE)
            .map(u -> Map.<String, Object>of("id", u.getId(), "name", u.getName(), "email", u.getEmail()))
            .collect(Collectors.toList());
    }
}
