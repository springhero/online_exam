package com.onlineexam.platform.service;

import com.onlineexam.platform.dto.AuthRequest;
import com.onlineexam.platform.dto.AuthResponse;
import com.onlineexam.platform.dto.RegisterRequest;
import com.onlineexam.platform.dto.UserResponse;
import com.onlineexam.platform.model.Role;
import com.onlineexam.platform.model.User;
import com.onlineexam.platform.repository.UserRepository;
import com.onlineexam.platform.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthResponse register(RegisterRequest request) {
        userRepository.findByEmail(request.email()).ifPresent(user -> {
            throw new IllegalArgumentException("Email already registered");
        });

        User user = new User();
        user.setFullName(request.fullName());
        user.setEmail(request.email().toLowerCase());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(Role.CANDIDATE);
        User saved = userRepository.save(user);

        return new AuthResponse(jwtService.generateToken(
                org.springframework.security.core.userdetails.User.withUsername(saved.getEmail())
                        .password(saved.getPassword())
                        .authorities("ROLE_" + saved.getRole().name())
                        .build()
        ), toResponse(saved));
    }

    public AuthResponse login(AuthRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );
        User user = userRepository.findByEmail(request.email().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));

        String token = jwtService.generateToken(
                org.springframework.security.core.userdetails.User.withUsername(user.getEmail())
                        .password(user.getPassword())
                        .authorities("ROLE_" + user.getRole().name())
                        .build()
        );
        return new AuthResponse(token, toResponse(user));
    }

    public UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }
}
