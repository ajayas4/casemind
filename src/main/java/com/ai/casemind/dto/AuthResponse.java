package com.ai.casemind.dto;

import com.ai.casemind.model.UserRole;
import lombok.Builder;
import lombok.Data;
import java.util.UUID;

@Data
@Builder
public class AuthResponse {
    private UUID userId;
    private UUID tenantId;
    private UserRole role;
    private String token;
}
