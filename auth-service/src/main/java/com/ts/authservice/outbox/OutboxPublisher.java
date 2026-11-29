package com.ts.authservice.outbox;

import com.ts.authservice.config.KafkaTopicConfig;
import com.ts.authservice.entity.OutboxEvent;
import com.ts.authservice.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.MDC;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisher {

    private static final int EVENT_VERSION = 1;
    private static final long SEND_TIMEOUT_SECONDS = 5;

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    @Scheduled(fixedDelay = 1000)
    @SchedulerLock(name = "publishOutboxEvents", lockAtLeastFor = "PT1S", lockAtMostFor = "PT2M")
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> events = outboxEventRepository.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc();
        if (events.isEmpty()) {
            return;
        }

        for (OutboxEvent event : events) {
            try {
                String messageJson = buildEnvelope(event);
                String key = event.getAggregateId().toString();

                ProducerRecord<String, String> record =
                        new ProducerRecord<>(KafkaTopicConfig.USER_EVENTS_TOPIC, key, messageJson);

                record.headers().add("eventType", event.getEventType().getBytes(StandardCharsets.UTF_8));
                String requestId = MDC.get("requestId");
                String correlationId = (requestId != null && !requestId.isBlank())
                        ? requestId
                        : event.getId().toString();
                record.headers().add("requestId", correlationId.getBytes(StandardCharsets.UTF_8));

                kafkaTemplate.send(record).get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);

                event.setPublishedAt(clock.instant());
                outboxEventRepository.save(event);
            } catch (Exception ex) {
                event.setAttempts(event.getAttempts() + 1);
                outboxEventRepository.save(event);
                log.error("Failed to publish outbox event {} (attempt {}): {}",
                        event.getId(), event.getAttempts(), ex.getMessage());
                break; // Preserve ordering: stop batch on first failure
            }
        }
    }

    private String buildEnvelope(OutboxEvent event) {
        JsonNode payloadNode = jsonMapper.readTree(event.getPayload());

        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("eventId", event.getId());
        envelope.put("eventType", event.getEventType());
        envelope.put("version", EVENT_VERSION);
        envelope.put("occurredAt", event.getCreatedAt());
        envelope.put("aggregateId", event.getAggregateId());
        envelope.put("payload", payloadNode);

        return jsonMapper.writeValueAsString(envelope);
    }
}