package com.callcenter.controller;

import com.callcenter.repository.UserRepository;
import com.callcenter.security.CustomUserDetailsService;
import com.callcenter.security.SecurityConfig;
import com.callcenter.service.AgentService;
import com.callcenter.service.CallQueueService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AgentController.class, QueueController.class})
@Import(SecurityConfig.class)
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AgentService agentService;
    @MockBean
    private CallQueueService callQueueService;
    @MockBean
    private CustomUserDetailsService customUserDetailsService;
    @MockBean
    private UserRepository userRepository;

    @Test
    void unauthenticatedApiRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/queue"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "AGENT")
    void agentRoleCannotCreateNewAgent403() throws Exception {
        mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "agentCode": "AGT-999",
                                  "fullName": "Test Agent",
                                  "email": "test@ccms.demo",
                                  "phoneNumber": "+1-555-0199"
                                }
                                """))
                .andExpect(status().isForbidden());
    }
}
