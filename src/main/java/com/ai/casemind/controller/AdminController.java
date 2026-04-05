package com.ai.casemind.controller;

import com.ai.casemind.dto.InviteUserRequest;
import com.ai.casemind.dto.InviteUserResponse;
import com.ai.casemind.dto.TenantCreateRequest;
import com.ai.casemind.dto.TenantCreateResponse;
import com.ai.casemind.model.Tenant;
import com.ai.casemind.model.User;
import com.ai.casemind.repository.TenantRepository;
import com.ai.casemind.repository.UserRepository;
import com.ai.casemind.security.UserDetailsImpl;
import com.ai.casemind.service.TenantService;
import com.ai.casemind.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private TenantService tenantService;

    @Autowired
    private UserService userService;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private UserRepository userRepository;

    @PostMapping("/tenants")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ResponseEntity<TenantCreateResponse> createTenant(@Valid @RequestBody TenantCreateRequest request) {
        TenantCreateResponse response = tenantService.createTenant(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/tenants")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ResponseEntity<List<Tenant>> listTenants() {
        return ResponseEntity.ok(tenantRepository.findAll());
    }

    @GetMapping("/tenants/{tenantId}/users")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ResponseEntity<List<User>> listTenantUsers(@PathVariable UUID tenantId) {
        return ResponseEntity.ok(userRepository.findByTenantId(tenantId));
    }

    @PostMapping("/users/invite")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<InviteUserResponse> inviteUser(
            @Valid @RequestBody InviteUserRequest request,
            @AuthenticationPrincipal UserDetailsImpl currentUser) {
        InviteUserResponse response = userService.inviteUser(request, currentUser.getTenantId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public ResponseEntity<List<User>> listMyUsers(@AuthenticationPrincipal UserDetailsImpl currentUser) {
        return ResponseEntity.ok(userRepository.findByTenantId(currentUser.getTenantId()));
    }
}
