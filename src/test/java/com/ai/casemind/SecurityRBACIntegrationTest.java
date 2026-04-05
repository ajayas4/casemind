package com.ai.casemind;

import com.ai.casemind.dto.TenantCreateRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class SecurityRBACIntegrationTest extends BaseIntegrationTest {

    @Test
    public void testRoleAccessControl() throws Exception {
        // 1. Attempt access without token -> 403 (or 401 depending on configuration)
        // Spring Security usually returns 403 Forbidden for unauthorized access by default if not specialized
        mockMvc.perform(post("/admin/tenants")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isForbidden());

        // 2. Setup a Tenant Admin
        testFullOnboardingAndLoginFlow_Helper();
        String tenantAdminToken = loginAndGetToken("boss@firm.ai", "Secret123!");

        // 3. Attempt access with TENANT_ADMIN token -> 403 Forbidden
        TenantCreateRequest req = new TenantCreateRequest();
        req.setName("Hackers Inc");
        req.setAdminEmail("hacker@firm.ai");

        mockMvc.perform(post("/admin/tenants")
                .header("Authorization", "Bearer " + tenantAdminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    private void testFullOnboardingAndLoginFlow_Helper() throws Exception {
        String platformToken = loginAndGetToken("admin@casemind.ai", "admin123");
        TenantCreateRequest createReq = new TenantCreateRequest();
        createReq.setName("Firm");
        createReq.setAdminEmail("boss@firm.ai");

        mockMvc.perform(post("/admin/tenants")
                .header("Authorization", "Bearer " + platformToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createReq)));

        String token = userRepository.findByEmail("boss@firm.ai").orElseThrow().getInviteToken();
        
        com.ai.casemind.dto.AcceptInviteRequest acceptReq = new com.ai.casemind.dto.AcceptInviteRequest();
        acceptReq.setToken(token);
        acceptReq.setPassword("Secret123!");

        mockMvc.perform(post("/auth/accept-invite")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(acceptReq)));
    }
}
