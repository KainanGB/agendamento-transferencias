package com.tokiomarine.transfers.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Topologia do RabbitMQ. Só é carregada com {@code app.messaging.enabled=true}
 * (perfil {@code rabbitmq}), para a aplicação subir sem broker.
 */
@Configuration
@EnableAsync
@ConditionalOnProperty(name = "app.messaging.enabled", havingValue = "true")
public class MessagingConfig {

    public static final String EXCHANGE = "transfers";
    public static final String SCHEDULED_ROUTING_KEY = "transfer.scheduled";
    public static final String SCHEDULED_QUEUE = "transfers.scheduled";
    public static final String DEAD_LETTER_EXCHANGE = "transfers.dlx";
    public static final String SCHEDULED_DLQ = "transfers.scheduled.dlq";

    @Bean
    TopicExchange transfersExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    TopicExchange deadLetterExchange() {
        return new TopicExchange(DEAD_LETTER_EXCHANGE);
    }

    @Bean
    Queue scheduledQueue() {
        return QueueBuilder.durable(SCHEDULED_QUEUE)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(SCHEDULED_ROUTING_KEY)
                .build();
    }

    @Bean
    Queue scheduledDeadLetterQueue() {
        return QueueBuilder.durable(SCHEDULED_DLQ).build();
    }

    @Bean
    Binding scheduledBinding() {
        return BindingBuilder.bind(scheduledQueue()).to(transfersExchange()).with(SCHEDULED_ROUTING_KEY);
    }

    @Bean
    Binding scheduledDeadLetterBinding() {
        return BindingBuilder.bind(scheduledDeadLetterQueue()).to(deadLetterExchange()).with(SCHEDULED_ROUTING_KEY);
    }

    @Bean
    MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
