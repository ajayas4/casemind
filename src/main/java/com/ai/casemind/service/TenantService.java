package com.ai.casemind.service;

import com.ai.casemind.dto.TenantCreateRequest;
import com.ai.casemind.dto.TenantCreateResponse;
import com.ai.casemind.model.*;
import com.ai.casemind.repository.TenantRepository;
import com.ai.casemind.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Slf4j
public class TenantService {

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public TenantCreateResponse createTenant(TenantCreateRequest request) {
        String slug = request.getName().toLowerCase().replaceAll("[^a-z0-9]", "-");

        Tenant tenant = Tenant.builder()
                .name(request.getName())
                .slug(slug)
                .adminEmail(request.getAdminEmail())
                .status(TenantStatus.PENDING)
                .build();

        tenant = tenantRepository.save(tenant);

        // Create Admin User with invite token
        String inviteToken = UUID.randomUUID().toString();
        User adminUser = User.builder()
                .tenantId(tenant.getId())
                .email(request.getAdminEmail())
                .fullName(request.getName() + " Admin")
                .role(UserRole.ROLE_TENANT_ADMIN)
                .status(UserStatus.INVITED)
                .inviteToken(inviteToken)
                .inviteExpiresAt(LocalDateTime.now().plusHours(72))
                .build();

        userRepository.save(adminUser);

        String inviteUrl = "http://localhost:5175/invite?token=" + inviteToken;
        log.info("Tenant created: {}. Invite URL: {}", tenant.getName(), inviteUrl);

        return TenantCreateResponse.builder()
                .tenantId(tenant.getId())
                .name(tenant.getName())
                .slug(tenant.getSlug())
                .adminEmail(tenant.getAdminEmail())
                .inviteToken(inviteToken)
                .inviteUrl(inviteUrl)
                .build();
    }
}
