package com.ai.casemind;

import com.ai.casemind.dto.AcceptInviteRequest;
import com.ai.casemind.dto.LoginRequest;
import com.ai.casemind.dto.TenantCreateRequest;
import com.ai.casemind.model.Tenant;
import com.ai.casemind.model.TenantStatus;
import com.ai.casemind.model.User;
import com.ai.casemind.model.UserStatus;
import com.ai.casemind.repository.TenantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class AuthFlowIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private TenantRepository tenantRepository;

    @Test
    public void testFullOnboardingAndLoginFlow() throws Exception {
        // 1. Setup: Create a Tenant (via Platform Admin)
        String platformToken = loginAndGetToken("admin@casemind.ai", "admin123");
        
        TenantCreateRequest createReq = new TenantCreateRequest();
        createReq.setName("Acme Law");
        createReq.setAdminEmail("admin@acmelaw.ai");

        mockMvc.perform(post("/admin/tenants")
                .header("Authorization", "Bearer " + platformToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated());

        User invitedUser = userRepository.findByEmail("admin@acmelaw.ai").orElseThrow();
        String inviteToken = invitedUser.getInviteToken();

        // 2. Accept Invite
        AcceptInviteRequest acceptReq = new AcceptInviteRequest();
        acceptReq.setToken(inviteToken);
        acceptReq.setPassword("Password123!");

        mockMvc.perform(post("/auth/accept-invite")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(acceptReq)))
                .andExpect(status().isOk());

        // 3. Verify User and Tenant are ACTIVE
        User activeUser = userRepository.findByEmail("admin@acmelaw.ai").orElseThrow();
        assertThat(activeUser.getStatus()).isEqualTo(UserStatus.ACTIVE);
        
        Tenant tenant = tenantRepository.findById(activeUser.getTenantId()).orElseThrow();
        assertThat(tenant.getStatus()).isEqualTo(TenantStatus.ACTIVE);

        // 4. Test Login
        LoginRequest loginReq = new LoginRequest();
        loginReq.setEmail("admin@acmelaw.ai");
        loginReq.setPassword("Password123!");

        mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.role").value("ROLE_TENANT_ADMIN"))
                .andExpect(jsonPath("$.tenantId").value(tenant.getId().toString()));

        // 5. Test Login with wrong password
        loginReq.setPassword("WrongPassword");
        mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isUnauthorized());
    }
}
