package com.tokiomarine.transfers.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import com.tokiomarine.transfers.domain.TransferScheduledEvent;

/**
 * Publica no RabbitMQ só depois do commit: nunca sai mensagem de uma transferência que não foi gravada.
 * O envio roda em segundo plano: com o broker fora, o agendamento responde na hora e a falha fica no log.
 */
@Component
@ConditionalOnProperty(name = "app.messaging.enabled", havingValue = "true")
public class TransferEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(TransferEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public TransferEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Async
    @TransactionalEventListener
    public void onTransferScheduled(TransferScheduledEvent event) {
        try {
            rabbitTemplate.convertAndSend(MessagingConfig.EXCHANGE, MessagingConfig.SCHEDULED_ROUTING_KEY, event);
            log.info("Evento enviado ao RabbitMQ: transferência {} agendada", event.getTransferId());
        } catch (AmqpException ex) {
            log.error("Falha ao publicar a transferência {} no RabbitMQ", event.getTransferId(), ex);
        }
    }
}
