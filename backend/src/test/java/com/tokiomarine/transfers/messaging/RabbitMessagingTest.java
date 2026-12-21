package com.tokiomarine.transfers.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.tokiomarine.transfers.domain.TransferScheduledEvent;

/**
 * Ponta a ponta com um RabbitMQ real (Testcontainers). Pulado quando não há Docker.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("rabbitmq")
@Testcontainers(disabledWithoutDocker = true)
class RabbitMessagingTest {

    @Container
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3.13-management");

    @DynamicPropertySource
    static void rabbitProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.rabbitmq.host", RABBIT::getHost);
        registry.add("spring.rabbitmq.port", RABBIT::getAmqpPort);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private RabbitListenerEndpointRegistry listeners;

    @Test
    void publishesScheduledTransferToQueue() throws Exception {
        // Para o consumidor de exemplo para ler a mensagem direto da fila.
        listeners.stop();
        String date = LocalDate.now().plusDays(5).toString();

        mvc.perform(post("/api/transfers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceAccount\":\"1234567890\",\"destinationAccount\":\"0987654321\","
                                + "\"amount\":100.00,\"transferDate\":\"" + date + "\"}"))
                .andExpect(status().isCreated());

        TransferScheduledEvent event = rabbitTemplate.receiveAndConvert(MessagingConfig.SCHEDULED_QUEUE, 5000,
                new ParameterizedTypeReference<TransferScheduledEvent>() { });

        assertThat(event).isNotNull();
        assertThat(event.getSourceAccount()).isEqualTo("1234567890");
        assertThat(event.getFee()).isEqualByComparingTo("12.00");
    }
}
