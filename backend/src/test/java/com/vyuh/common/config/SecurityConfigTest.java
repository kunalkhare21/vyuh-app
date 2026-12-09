
package com.vyuh.common.config;

import com.vyuh.auth.service.JwtService;
import com.vyuh.user.User;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.jwt.expiration-ms=86400000",
        "app.platform-admin.email=platform-admin@example.test",
        "app.platform-admin.password=test-only-platform-password"
})
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk());
    }

    @Test
    void workspaceEndpointRejectsUnauthenticatedRequest()
            throws Exception {
        mockMvc.perform(get("/api/workspaces"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginEndpointIsPublicEvenWithInvalidCredentials()
            throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            "{\"email\":\"nobody@example.com\","
                            + "\"password\":\"WrongPassword123!\"}"
                        ))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void workspaceEndpointRejectsMalformedBearerToken()
            throws Exception {
        mockMvc.perform(get("/api/workspaces")
                        .header(
                            "Authorization",
                            "Bearer invalid.token.value"
                        ))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void actuatorHealthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void actuatorInfoEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk());
    }

    @Test
    void platformAdminApiRequiresPlatformAdminToken() throws Exception {
        mockMvc.perform(get("/api/platform-admin/modules"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void platformAdminLoginIssuesTokenForSeparateApi() throws Exception {
        MvcResult loginResult = mockMvc.perform(
                        post("/api/platform-admin/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"email\":\"platform-admin@example.test\","
                                        + "\"password\":\"test-only-platform-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(
                loginResult.getResponse().getContentAsString())
                .get("token")
                .asText();
        assertNotNull(token);

        mockMvc.perform(get("/api/platform-admin/modules")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/platform-admin/workspaces")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/platform-admin/settings")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void appUserTokenCannotAccessPlatformAdminApi() throws Exception {
        User user = new User("Test User", "user@example.test", "hash");
        ReflectionTestUtils.setField(user, "id", 1L);
        String appToken = jwtService.generateToken(user);

        mockMvc.perform(get("/api/platform-admin/modules")
                        .header("Authorization", "Bearer " + appToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownEndpointIsDeniedByDefault() throws Exception {
        mockMvc.perform(get("/not-a-real-route"))
                .andExpect(status().isUnauthorized());
    }
}
