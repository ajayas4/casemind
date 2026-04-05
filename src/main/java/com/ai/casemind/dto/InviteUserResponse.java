package com.ai.casemind.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class InviteUserResponse {
    private String email;
    private String fullName;
    private String inviteToken;
    private String inviteUrl;
}
