package com.aics.kb.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "aics.document.exchange";
    public static final String QUEUE = "aics.document.process";
    public static final String ROUTING_KEY = "document.process";

    @Bean
    public DirectExchange documentExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue documentQueue() {
        return new Queue(QUEUE, true);
    }

    @Bean
    public Binding documentBinding(DirectExchange documentExchange, Queue documentQueue) {
        return BindingBuilder.bind(documentQueue).to(documentExchange).with(ROUTING_KEY);
    }
}
