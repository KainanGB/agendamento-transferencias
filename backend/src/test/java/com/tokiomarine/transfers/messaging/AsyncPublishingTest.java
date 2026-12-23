package com.tokiomarine.transfers.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import com.tokiomarine.transfers.application.ScheduleTransferCommand;
import com.tokiomarine.transfers.application.TransferService;

/** Um broker lento ou fora do ar não pode segurar a resposta do agendamento. */
@SpringBootTest(properties = "spring.rabbitmq.listener.simple.auto-startup=false")
@ActiveProfiles("rabbitmq")
class AsyncPublishingTest {

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private TransferService service;

    @Autowired
    private Clock clock;

    @Test
    void publishesOutsideTheRequestThread() throws Exception {
        CompletableFuture<Thread> publisherThread = new CompletableFuture<>();
        doAnswer(invocation -> publisherThread.complete(Thread.currentThread()))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));

        service.schedule(new ScheduleTransferCommand("1234567890", "0987654321",
                new BigDecimal("100.00"), LocalDate.now(clock)));

        assertThat(publisherThread.get(5, TimeUnit.SECONDS)).isNotSameAs(Thread.currentThread());
    }
}
