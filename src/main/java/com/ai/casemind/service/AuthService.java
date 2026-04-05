package com.ai.casemind.service;

import com.ai.casemind.dto.AcceptInviteRequest;
import com.ai.casemind.dto.AuthResponse;
import com.ai.casemind.dto.LoginRequest;
import com.ai.casemind.exception.InvalidTokenException;
import com.ai.casemind.exception.ResourceNotFoundException;
import com.ai.casemind.model.*;
import com.ai.casemind.repository.TenantRepository;
import com.ai.casemind.repository.UserRepository;
import com.ai.casemind.security.JwtUtils;
import com.ai.casemind.security.UserDetailsImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtils jwtUtils;

    @Transactional
    public void acceptInvite(AcceptInviteRequest request) {
        User user = userRepository.findByInviteToken(request.getToken())
                .orElseThrow(() -> new InvalidTokenException("Invalid invite token"));

        if (user.getStatus() != UserStatus.INVITED) {
            throw new InvalidTokenException("Invite has already been accepted or is invalid");
        }

        if (user.getInviteExpiresAt().isBefore(LocalDateTime.now())) {
            throw new InvalidTokenException("Invite token has expired");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setStatus(UserStatus.ACTIVE);
        user.setInviteToken(null);
        user.setInviteExpiresAt(null);
        userRepository.save(user);

        // Activate Tenant if it's the admin
        if (user.getRole() == UserRole.ROLE_TENANT_ADMIN) {
            Tenant tenant = tenantRepository.findById(user.getTenantId())
                    .orElseThrow(() -> new ResourceNotFoundException("Tenant not found"));
            tenant.setStatus(TenantStatus.ACTIVE);
            tenantRepository.save(tenant);
        }
    }

    public AuthResponse login(LoginRequest request) {
        // Authenticate credentials first
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new InvalidTokenException("User not active");
        }

        String token = jwtUtils.generateToken(user);

        return AuthResponse.builder()
                .userId(user.getId())
                .tenantId(user.getTenantId())
                .role(user.getRole())
                .token(token)
                .build();
    }
}
