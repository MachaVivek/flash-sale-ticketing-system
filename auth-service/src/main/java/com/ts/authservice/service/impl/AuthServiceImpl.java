package com.ts.authservice.service.impl;

import com.ts.authservice.dto.request.RegisterRequest;
import com.ts.authservice.dto.response.MessageResponse;
import com.ts.authservice.entity.Role;
import com.ts.authservice.entity.User;
import com.ts.authservice.entity.UserStatus;
import com.ts.authservice.exception.EmailAlreadyRegisteredException;
import com.ts.authservice.repository.UserRepository;
import com.ts.authservice.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public MessageResponse register(RegisterRequest request) {
        String email = request.email().trim();
        String name = request.name().trim();
        String encodedPassword = passwordEncoder.encode(request.password());

        User user = userRepository.findByEmailLower(email)
                .map(existing -> {
                    if (existing.isEmailVerified()) {
                        throw new EmailAlreadyRegisteredException();
                    }
                    existing.setName(name);
                    existing.setPasswordHash(encodedPassword);
                    return existing;
                })
                .orElseGet(() -> {
                    User newUser = new User();
                    newUser.setName(name);
                    newUser.setEmail(email);
                    newUser.setPasswordHash(encodedPassword);
                    newUser.setRole(Role.USER);
                    newUser.setStatus(UserStatus.ACTIVE);
                    return newUser;
                });

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new EmailAlreadyRegisteredException();
        }

        return new MessageResponse("Registration successful. Please check your email to verify your account.");
    }
}