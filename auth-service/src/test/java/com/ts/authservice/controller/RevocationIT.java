package com.ts.authservice.controller;

import com.ts.authservice.BaseIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Revocation Integration")
class RevocationIT extends BaseIntegrationTest {

    @Test
    void logout_shouldImmediatelyRejectAccessToken_whenUsedOnProtectedEndpoint() throws Exception {
        // Arrange
        String email = "logout@example.com";
        String password = "Str0ng!Password#2026";
        registerAndVerify("Logout User", email, password);
        LoginSession session = login(email, password);

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + session.accessToken()))
                .andExpect(status().isOk());

        // Act
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + session.accessToken())
                        .cookie(session.refreshCookie()))
                .andExpect(status().isNoContent());

        // Assert
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + session.accessToken()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutAll_shouldRevokeTokensAcrossAllDevices_whenUserHasMultipleSessions() throws Exception {
        // Arrange
        String email = "multidevice@example.com";
        String password = "Str0ng!Password#2026";
        registerAndVerify("Multi Device", email, password);

        LoginSession deviceOne = login(email, password);
        LoginSession deviceTwo = login(email, password);

        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + deviceOne.accessToken()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + deviceTwo.accessToken()))
                .andExpect(status().isOk());

        // Act: deviceOne triggers logout-all
        mockMvc.perform(post("/api/v1/auth/logout-all")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + deviceOne.accessToken()))
                .andExpect(status().isNoContent());

        // Assert: both deviceOne and deviceTwo access tokens and refresh tokens are revoked
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + deviceOne.accessToken()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + deviceTwo.accessToken()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(deviceTwo.refreshCookie()))
                .andExpect(status().isUnauthorized());
    }
}
