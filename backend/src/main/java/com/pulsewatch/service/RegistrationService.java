package com.pulsewatch.service;

import com.pulsewatch.dto.RegisterRequest;
import com.pulsewatch.dto.UserResponse;
import com.pulsewatch.entity.AppUser;
import com.pulsewatch.exception.ConflictException;
import com.pulsewatch.repository.AppUserRepository;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String username = request.username().trim();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with that email already exists.");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("That username is already taken.");
        }
        AppUser saved = userRepository.save(new AppUser(
                username, email, passwordEncoder.encode(request.password())));
        return new UserResponse(saved.getId(), saved.getUsername(), saved.getEmail(), saved.getCreatedAt());
    }
}


