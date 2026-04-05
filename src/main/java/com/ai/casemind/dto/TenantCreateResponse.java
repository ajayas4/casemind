package com.ai.casemind.dto;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class TenantCreateResponse {
    private UUID tenantId;
    private String name;
    private String slug;
    private String adminEmail;
    private String inviteToken;
    private String inviteUrl;
}
