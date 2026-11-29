package com.ts.authservice.controller;

import com.ts.authservice.BaseIntegrationTest;
import com.ts.authservice.dto.request.LoginRequest;
import com.ts.authservice.dto.request.RegisterRequest;
import com.ts.authservice.dto.request.VerifyEmailRequest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("AuthController Integration")
class AuthControllerIT extends BaseIntegrationTest {

    @Test
    void fullAuthFlow_shouldRegisterVerifyLoginRefreshAndLogout_whenValidCredentialsProvided() throws Exception {
        // Arrange
        String name = "Alice Johnson";
        String email = "alice@example.com";
        String password = "Str0ng!Password#2026";

        // Act & Assert 1: Register
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(new RegisterRequest(name, email, password))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").isNotEmpty());

        String rawVerificationToken = extractLatestVerificationToken();

        // Act & Assert 2: Verify email
        mockMvc.perform(post("/api/v1/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(new VerifyEmailRequest(rawVerificationToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isNotEmpty());

        // Act & Assert 3: Login
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(email))
                .andReturn();

        JsonNode loginBody = jsonMapper.readTree(loginResult.getResponse().getContentAsString());
        String firstAccessToken = loginBody.get("accessToken").asString();
        Cookie firstRefreshCookie = loginResult.getResponse().getCookie("refresh_token");
        assertThat(firstRefreshCookie).isNotNull();

        // Act & Assert 4: Refresh rotates cookie and issues new access token
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(firstRefreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        JsonNode refreshBody = jsonMapper.readTree(refreshResult.getResponse().getContentAsString());
        String rotatedAccessToken = refreshBody.get("accessToken").asString();
        Cookie rotatedRefreshCookie = refreshResult.getResponse().getCookie("refresh_token");
        assertThat(rotatedRefreshCookie).isNotNull();
        assertThat(rotatedRefreshCookie.getValue()).isNotEqualTo(firstRefreshCookie.getValue());
        assertThat(rotatedAccessToken).isNotBlank();

        // Act & Assert 5: Access protected endpoint with rotated access token
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rotatedAccessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));

        // Act & Assert 6: Logout
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rotatedAccessToken)
                        .cookie(rotatedRefreshCookie))
                .andExpect(status().isNoContent());

        // Act & Assert 7: Logged-out access token is rejected
        mockMvc.perform(get("/api/v1/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + rotatedAccessToken))
                .andExpect(status().isUnauthorized());

        assertThat(firstAccessToken).isNotBlank();
    }
}
