package com.skillbridge.security;

import com.skillbridge.entity.StudentProfile;
import com.skillbridge.entity.User;
import com.skillbridge.exception.ApiException;
import com.skillbridge.repository.StudentProfileRepository;
import com.skillbridge.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Resolves the authenticated user / student profile for the current request. */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;

    public CurrentUserService(UserRepository userRepository, StudentProfileRepository studentProfileRepository) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
    }

    public String email() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return authentication.getName();
    }

    public User user() {
        return userRepository.findByEmailIgnoreCase(email())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated account no longer exists"));
    }

    public StudentProfile student() {
        User user = user();
        return studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student profile not found for the current account"));
    }

    public boolean isAdmin() {
        return SecurityContextHolder.getContext().getAuthentication() != null
                && SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
