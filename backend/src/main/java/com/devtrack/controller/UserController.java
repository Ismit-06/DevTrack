package com.devtrack.controller;

import com.devtrack.dto.ChangePasswordRequest;
import com.devtrack.dto.UpdateProfileRequest;
import com.devtrack.dto.UserProfileResponse;
import com.devtrack.enums.Role;
import com.devtrack.exception.TaskNotFoundException;
import com.devtrack.model.User;
import com.devtrack.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public List<UserProfileResponse> listUsers() {
        return userRepository.findAll().stream()
                .map(UserProfileResponse::from)
                .toList();
    }

    @GetMapping("/me")
    public UserProfileResponse getMyProfile(Authentication auth) {
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new TaskNotFoundException(auth.getName()));
        return UserProfileResponse.from(user);
    }

    @PutMapping("/me")
    public UserProfileResponse updateMyProfile(
            Authentication auth,
            @Valid @RequestBody UpdateProfileRequest request) {
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new TaskNotFoundException(auth.getName()));
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        return UserProfileResponse.from(userRepository.save(user));
    }

    @PutMapping("/me/password")
    public String changePassword(
            Authentication auth,
            @Valid @RequestBody ChangePasswordRequest request) {
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new TaskNotFoundException(auth.getName()));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        return "Password updated successfully";
    }

    @PatchMapping("/{username}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public UserProfileResponse updateUserRole(
            @PathVariable String username,
            @RequestParam Role role) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new TaskNotFoundException(username));
        user.setRole(role);
        return UserProfileResponse.from(userRepository.save(user));
    }
}
