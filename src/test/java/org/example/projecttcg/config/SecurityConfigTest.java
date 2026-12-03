package org.example.projecttcg.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void adminSyncApi_requiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/sync/status"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void adminSyncApi_forbiddenForMember() throws Exception {
        mockMvc.perform(get("/api/admin/sync/status"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSyncApi_allowedForAdmin() throws Exception {
        mockMvc.perform(get("/api/admin/sync/status"))
                .andExpect(result -> org.junit.jupiter.api.Assertions.assertNotEquals(403, result.getResponse().getStatus()));
    }

    @Test
    @WithMockUser(roles = "MEMBER")
    void sellerDashboard_forbiddenForMember() throws Exception {
        mockMvc.perform(get("/seller/dashboard"))
                .andExpect(status().isForbidden());
    }
}
