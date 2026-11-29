package com.ts.authservice;

import com.ts.authservice.dto.request.LoginRequest;
import com.ts.authservice.dto.request.RegisterRequest;
import com.ts.authservice.dto.request.VerifyEmailRequest;
import com.ts.authservice.entity.OutboxEvent;
import com.ts.authservice.repository.OutboxEventRepository;
import com.ts.authservice.repository.RefreshTokenRepository;
import com.ts.authservice.repository.UserRepository;
import com.ts.authservice.repository.VerificationTokenRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JsonMapper jsonMapper;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected VerificationTokenRepository verificationTokenRepository;

    @Autowired
    protected RefreshTokenRepository refreshTokenRepository;

    @Autowired
    protected OutboxEventRepository outboxEventRepository;

    @Autowired
    protected StringRedisTemplate redisTemplate;

    @BeforeEach
    void cleanDatabaseAndRedis() {
        outboxEventRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        verificationTokenRepository.deleteAll();
        userRepository.deleteAll();

        Objects.requireNonNull(redisTemplate.getConnectionFactory())
                .getConnection()
                .serverCommands()
                .flushDb();
    }

    protected void registerAndVerify(String name, String email, String password) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(new RegisterRequest(name, email, password))))
                .andExpect(status().isAccepted());

        String rawToken = extractLatestVerificationToken();

        mockMvc.perform(post("/api/v1/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(new VerifyEmailRequest(rawToken))))
                .andExpect(status().isOk());
    }

    protected String extractLatestVerificationToken() {
        List<OutboxEvent> events = outboxEventRepository.findAll();
        assertThat(events).isNotEmpty();

        OutboxEvent latest = events.getLast();
        JsonNode payload = jsonMapper.readTree(latest.getPayload());
        String verificationLink = payload.get("verificationLink").asString();
        return verificationLink.substring(verificationLink.indexOf("token=") + "token=".length());
    }

    protected LoginSession login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode body = jsonMapper.readTree(result.getResponse().getContentAsString());
        String accessToken = body.get("accessToken").asString();
        Cookie refreshCookie = result.getResponse().getCookie("refresh_token");
        assertThat(refreshCookie).isNotNull();

        return new LoginSession(accessToken, refreshCookie);
    }

    protected record LoginSession(String accessToken, Cookie refreshCookie) {
    }
}
