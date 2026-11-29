package com.ts.authservice.controller;

import com.ts.authservice.BaseIntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("RefreshTokenReuse Integration")
class RefreshTokenReuseIT extends BaseIntegrationTest {

    @Test
    void refresh_shouldRevokeEntireTokenFamily_whenOldRefreshTokenIsReused() throws Exception {
        // Arrange
        String email = "reuse@example.com";
        String password = "Str0ng!Password#2026";
        registerAndVerify("Reuse Tester", email, password);

        LoginSession session = login(email, password);
        Cookie token1 = session.refreshCookie();

        MvcResult firstRefresh = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(token1))
                .andExpect(status().isOk())
                .andReturn();
        Cookie token2 = firstRefresh.getResponse().getCookie("refresh_token");
        assertThat(token2).isNotNull();

        // Act: replay already-used token1
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(token1))
                .andExpect(status().isUnauthorized());

        // Assert: legitimate token2 in the same family is now also revoked
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(token2))
                .andExpect(status().isUnauthorized());
    }
}
