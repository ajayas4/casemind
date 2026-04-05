package com.ai.casemind.service;

import com.ai.casemind.dto.InviteUserRequest;
import com.ai.casemind.dto.InviteUserResponse;
import com.ai.casemind.model.*;
import com.ai.casemind.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public InviteUserResponse inviteUser(InviteUserRequest request, UUID tenantId) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("User with this email already exists");
        }

        String inviteToken = UUID.randomUUID().toString();

        User user = User.builder()
                .tenantId(tenantId)
                .email(request.getEmail())
                .fullName(request.getFullName())
                .role(UserRole.ROLE_TENANT_USER)
                .status(UserStatus.INVITED)
                .inviteToken(inviteToken)
                .inviteExpiresAt(LocalDateTime.now().plusHours(72))
                .build();

        userRepository.save(user);

        String inviteUrl = "http://localhost:5175/invite?token=" + inviteToken;
        log.info("User invited: {}. Invite URL: {}", request.getEmail(), inviteUrl);

        return InviteUserResponse.builder()
                .email(request.getEmail())
                .fullName(request.getFullName())
                .inviteToken(inviteToken)
                .inviteUrl(inviteUrl)
                .build();
    }
}
