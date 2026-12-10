package com.malinda.mediqueue.controller;

import com.malinda.mediqueue.entity.User;
import com.malinda.mediqueue.enums.Role;
import com.malinda.mediqueue.exception.ResourceNotFoundException;
import com.malinda.mediqueue.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @GetMapping("/me")
    public ResponseEntity<Object> getCurrentUserProfile(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        return ResponseEntity.ok(Map.of(
                "id", user.getId(),
                "fullName", user.getFullName(),
                "email", user.getEmail(),
                "phoneNumber", user.getPhoneNumber(),
                "role", user.getRole(),
                "createdAt", user.getCreatedAt()
        ));
    }

    @GetMapping("/doctors")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Object> getRegisteredDoctorUsers() {
        var doctorUsers = userRepository.findAll().stream()
                .filter(user -> user.getRole() == Role.DOCTOR)
                .map(user -> {
                    var dto = new HashMap<String, Object>();
                    dto.put("id", user.getId());
                    dto.put("fullName", user.getFullName());
                    dto.put("email", user.getEmail());
                    return dto;
                })
                .toList();

        return ResponseEntity.ok(doctorUsers);
    }
}