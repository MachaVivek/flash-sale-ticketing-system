package com.ts.authservice.outbox;

import com.ts.authservice.BaseIntegrationTest;
import com.ts.authservice.config.KafkaTopicConfig;
import com.ts.authservice.dto.request.RegisterRequest;
import com.ts.authservice.entity.OutboxEvent;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.kafka.KafkaContainer;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.reset;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("OutboxPublisher Integration")
class OutboxPublisherIT extends BaseIntegrationTest {

    @Autowired
    private OutboxPublisher outboxPublisher;

    @MockitoSpyBean
    private KafkaTemplate<?, ?> kafkaTemplate;

    @Autowired
    private KafkaContainer kafkaContainer;

    @Test
    void publishPendingEvents_shouldSendEventToKafkaAndMarkPublished_whenOutboxEventExists() throws Exception {
        // Arrange
        String email = "outbox@example.com";
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(
                                new RegisterRequest("Outbox User", email, "Str0ng!Password#2026"))))
                .andExpect(status().isAccepted());

        try (KafkaConsumer<String, String> consumer = createConsumer()) {
            consumer.subscribe(Collections.singletonList(KafkaTopicConfig.USER_EVENTS_TOPIC));

            // Act
            outboxPublisher.publishPendingEvents();

            // Assert: Kafka received the event
            ConsumerRecord<String, String> record = pollForEmail(consumer, email);
            assertThat(record).isNotNull();
            assertThat(new String(record.headers().lastHeader("eventType").value(), StandardCharsets.UTF_8))
                    .isEqualTo("user.verification-requested");

            JsonNode envelope = jsonMapper.readTree(record.value());
            assertThat(envelope.get("eventType").asString()).isEqualTo("user.verification-requested");
            assertThat(envelope.get("version").asInt()).isEqualTo(1);
            assertThat(envelope.get("payload").get("email").asString()).isEqualTo(email);

            // Assert: DB row marked published
            List<OutboxEvent> events = outboxEventRepository.findAll();
            assertThat(events).hasSize(1);
            assertThat(events.getFirst().getPublishedAt()).isNotNull();
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void publishPendingEvents_shouldStopBatchAndPreserveOrdering_whenSendFails() throws Exception {
        // Arrange: create two outbox events
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(
                                new RegisterRequest("First User", "first@example.com", "Str0ng!Password#2026"))))
                .andExpect(status().isAccepted());
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(
                                new RegisterRequest("Second User", "second@example.com", "Str0ng!Password#2026"))))
                .andExpect(status().isAccepted());

        CompletableFuture<Object> failedFuture = CompletableFuture.failedFuture(new RuntimeException("Kafka down"));
        doReturn(failedFuture).when(kafkaTemplate).send(any(ProducerRecord.class));

        // Act: publish fails on first event
        outboxPublisher.publishPendingEvents();

        // Assert: first event attempts == 1, neither event is published
        List<OutboxEvent> afterFailure = outboxEventRepository.findAll().stream()
                .sorted(Comparator.comparing(OutboxEvent::getCreatedAt))
                .toList();
        assertThat(afterFailure).hasSize(2);
        assertThat(afterFailure.get(0).getAttempts()).isEqualTo(1);
        assertThat(afterFailure.get(0).getPublishedAt()).isNull();
        assertThat(afterFailure.get(1).getAttempts()).isEqualTo(0);
        assertThat(afterFailure.get(1).getPublishedAt()).isNull();

        // Act 2: Kafka recovers and publisher retries
        reset(kafkaTemplate);
        outboxPublisher.publishPendingEvents();

        // Assert 2: both events are now published
        List<OutboxEvent> afterRecovery = outboxEventRepository.findAll();
        assertThat(afterRecovery).allSatisfy(event -> assertThat(event.getPublishedAt()).isNotNull());
    }

    private KafkaConsumer<String, String> createConsumer() {
        Map<String, Object> props = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaContainer.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "outbox-it-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class
        );
        return new KafkaConsumer<>(props);
    }

    private ConsumerRecord<String, String> pollForEmail(KafkaConsumer<String, String> consumer, String email) {
        long deadline = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < deadline) {
            ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
            for (ConsumerRecord<String, String> record : records) {
                if (record.value().contains(email)) {
                    return record;
                }
            }
        }
        return null;
    }
}
