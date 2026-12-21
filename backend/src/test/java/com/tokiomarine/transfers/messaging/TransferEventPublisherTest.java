package com.tokiomarine.transfers.messaging;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import com.tokiomarine.transfers.domain.TransferScheduledEvent;

class TransferEventPublisherTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final TransferEventPublisher publisher = new TransferEventPublisher(rabbitTemplate);

    private final TransferScheduledEvent event = new TransferScheduledEvent(1L, "1234567890", "0987654321",
            new BigDecimal("100.00"), new BigDecimal("12.00"), LocalDate.of(2026, 1, 15), LocalDate.of(2026, 1, 10));

    @Test
    void sendsEventToTransfersExchange() {
        publisher.onTransferScheduled(event);

        verify(rabbitTemplate).convertAndSend("transfers", "transfer.scheduled", event);
    }

    @Test
    void brokerOutageDoesNotBreakScheduling() {
        doThrow(new AmqpConnectException(new RuntimeException("broker fora")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));

        assertThatCode(() -> publisher.onTransferScheduled(event)).doesNotThrowAnyException();
    }
}
