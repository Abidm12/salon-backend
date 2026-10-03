package com.salon.admin;

import com.salon.common.ResourceNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    public record MeResponse(Long id, String email, String fullName, Role role) {}

    private final AdminUserRepository adminUserRepository;

    public AdminController(AdminUserRepository adminUserRepository) {
        this.adminUserRepository = adminUserRepository;
    }

    /** Smoke-test endpoint: proves the JWT filter and ADMIN role check work. */
    @GetMapping("/me")
    public MeResponse me(Authentication authentication) {
        AdminUser admin = adminUserRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));
        return new MeResponse(admin.getId(), admin.getEmail(), admin.getFullName(), admin.getRole());
    }
}
