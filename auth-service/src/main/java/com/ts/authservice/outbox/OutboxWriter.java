package com.ts.authservice.outbox;

import com.ts.authservice.entity.OutboxEvent;
import com.ts.authservice.entity.User;
import com.ts.authservice.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxWriter {

    private final OutboxEventRepository outboxEventRepository;
    private final JsonMapper jsonMapper;
    private final Clock clock;
    private final Environment environment;

    @Value("${app.auth.verification-url:http://localhost:3000/verify-email}")
    private String verificationBaseUrl;

    public void writeVerificationRequested(User user, String rawToken) {
        String verificationLink = verificationBaseUrl + "?token=" + rawToken;

        Map<String, Object> payload = Map.of(
                "userId", user.getId(),
                "email", user.getEmail(),
                "name", user.getName(),
                "verificationLink", verificationLink
        );

        OutboxEvent event = new OutboxEvent();
        event.setAggregateId(user.getId());
        event.setEventType("user.verification-requested");
        event.setPayload(jsonMapper.writeValueAsString(payload));
        event.setCreatedAt(clock.instant());
        outboxEventRepository.save(event);

        if (environment.matchesProfiles("local", "default")) {
            log.info("[LOCAL] Verification link for {}: {}", user.getEmail(), verificationLink);
        }
    }
}