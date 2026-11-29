package com.ts.authservice.controller;

import com.ts.authservice.BaseIntegrationTest;
import com.ts.authservice.dto.request.UpdateUserStatusRequest;
import com.ts.authservice.entity.Role;
import com.ts.authservice.entity.User;
import com.ts.authservice.entity.UserStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("AdminUserController Integration")
class AdminUserControllerIT extends BaseIntegrationTest {

    @Test
    void listUsers_shouldReturn403_whenCalledByRegularUser() throws Exception {
        // Arrange
        String email = "normal@example.com";
        String password = "Str0ng!Password#2026";
        registerAndVerify("Normal User", email, password);
        LoginSession userSession = login(email, password);

        // Act & Assert
        mockMvc.perform(get("/api/v1/admin/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + userSession.accessToken()))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateStatus_shouldBlockUserAndImmediatelyRevokeTokens_whenCalledByAdmin() throws Exception {
        // Arrange
        String adminEmail = "admin@example.com";
        String userEmail = "target@example.com";
        String password = "Str0ng!Password#2026";

        registerAndVerify("Admin User", adminEmail, password);
        User admin = userRepository.findByEmailLower(adminEmail).orElseThrow();
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);

        registerAndVerify("Target User", userEmail, password);
        User targetUser = userRepository.findByEmailLower(userEmail).orElseThrow();

        LoginSession adminSession = login(adminEmail, password);
        LoginSession targetSession = login(userEmail, password);

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + targetSession.accessToken()))
                .andExpect(status().isOk());

        // Act: admin blocks target user
        mockMvc.perform(patch("/api/v1/admin/users/{id}/status", targetUser.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminSession.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(new UpdateUserStatusRequest(UserStatus.BLOCKED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"));

        // Assert: target user's existing access token is immediately rejected
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + targetSession.accessToken()))
                .andExpect(status().isUnauthorized());
    }
}
