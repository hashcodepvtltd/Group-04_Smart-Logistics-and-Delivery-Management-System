package com.logiflow.delivery.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_NAME = "logiflow.exchange";
    public static final String ORDER_DISPATCHED_QUEUE = "delivery.order.dispatched.queue";
    public static final String ROUTING_KEY_ORDER_DISPATCHED = "order.dispatched";
    public static final String ROUTING_KEY_DELIVERY_STATUS_UPDATED = "delivery.status.updated";

    @Bean
    public TopicExchange logiflowExchange() {
        return new TopicExchange(EXCHANGE_NAME);
    }

    @Bean
    public Queue orderDispatchedQueue() {
        return new Queue(ORDER_DISPATCHED_QUEUE, true);
    }

    @Bean
    public Binding bindingOrderDispatched(Queue orderDispatchedQueue, TopicExchange logiflowExchange) {
        return BindingBuilder.bind(orderDispatchedQueue).to(logiflowExchange).with(ROUTING_KEY_ORDER_DISPATCHED);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}
