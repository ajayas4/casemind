package com.ai.casemind;

import com.ai.casemind.dto.TenantCreateRequest;
import com.ai.casemind.model.Tenant;
import com.ai.casemind.model.User;
import com.ai.casemind.model.UserStatus;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class AdminFlowIntegrationTest extends BaseIntegrationTest {

    @Test
    public void testCreateTenantFlow() throws Exception {
        // 1. Initial Login as Platform Admin (seeded by DataInitializer in test mode too)
        String token = loginAndGetToken("admin@casemind.ai", "admin123");

        // 2. Create Tenant
        TenantCreateRequest request = new TenantCreateRequest();
        request.setName("Test Law Firm");
        request.setAdminEmail("test-admin@lawfirm.com");

        MvcResult result = mockMvc.perform(post("/admin/tenants")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Test Law Firm"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        // 3. Verify Database State
        Tenant tenant = objectMapper.readValue(result.getResponse().getContentAsString(), Tenant.class);
        assertThat(tenant.getSlug()).isEqualTo("test-law-firm");

        Optional<User> adminUser = userRepository.findByEmail("test-admin@lawfirm.com");
        assertThat(adminUser).isPresent();
        assertThat(adminUser.get().getStatus()).isEqualTo(UserStatus.INVITED);
        assertThat(adminUser.get().getInviteToken()).isNotNull();
    }
}
