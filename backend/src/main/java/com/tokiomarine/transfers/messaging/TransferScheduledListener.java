package com.tokiomarine.transfers.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.tokiomarine.transfers.domain.TransferScheduledEvent;

/**
 * Consumidor de exemplo: simula a notificação ao cliente.
 * Em produção seria outro serviço (e-mail, push, antifraude) lendo a mesma fila.
 */
@Component
@ConditionalOnProperty(name = "app.messaging.enabled", havingValue = "true")
public class TransferScheduledListener {

    private static final Logger log = LoggerFactory.getLogger(TransferScheduledListener.class);

    @RabbitListener(queues = MessagingConfig.SCHEDULED_QUEUE)
    public void onMessage(TransferScheduledEvent event) {
        log.info("Notificação: transferência {} de {} para {} no valor de {} (taxa {}) agendada para {}",
                event.getTransferId(), event.getSourceAccount(), event.getDestinationAccount(),
                event.getAmount(), event.getFee(), event.getTransferDate());
    }
}
