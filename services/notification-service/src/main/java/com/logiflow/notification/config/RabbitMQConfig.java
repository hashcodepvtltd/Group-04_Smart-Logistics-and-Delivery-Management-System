package com.logiflow.notification.config;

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

    // Queues
    public static final String QUEUE_ORDER_CREATED = "notification.order.created.queue";
    public static final String QUEUE_ORDER_CANCELLED = "notification.order.cancelled.queue";
    public static final String QUEUE_ORDER_DISPATCHED = "notification.order.dispatched.queue";
    public static final String QUEUE_DELIVERY_STATUS = "notification.delivery.status.queue";
    public static final String QUEUE_PAYMENT_COMPLETED = "notification.payment.completed.queue";

    // Routing Keys
    public static final String ROUTING_KEY_ORDER_CREATED = "order.created";
    public static final String ROUTING_KEY_ORDER_CANCELLED = "order.cancelled";
    public static final String ROUTING_KEY_ORDER_DISPATCHED = "order.dispatched";
    public static final String ROUTING_KEY_DELIVERY_STATUS = "delivery.status.updated";
    public static final String ROUTING_KEY_PAYMENT_COMPLETED = "payment.completed";

    @Bean
    public TopicExchange logiflowExchange() {
        return new TopicExchange(EXCHANGE_NAME);
    }

    @Bean
    public Queue orderCreatedQueue() {
        return new Queue(QUEUE_ORDER_CREATED, true);
    }

    @Bean
    public Binding bindingOrderCreated(Queue orderCreatedQueue, TopicExchange logiflowExchange) {
        return BindingBuilder.bind(orderCreatedQueue).to(logiflowExchange).with(ROUTING_KEY_ORDER_CREATED);
    }

    @Bean
    public Queue orderCancelledQueue() {
        return new Queue(QUEUE_ORDER_CANCELLED, true);
    }

    @Bean
    public Binding bindingOrderCancelled(Queue orderCancelledQueue, TopicExchange logiflowExchange) {
        return BindingBuilder.bind(orderCancelledQueue).to(logiflowExchange).with(ROUTING_KEY_ORDER_CANCELLED);
    }

    @Bean
    public Queue orderDispatchedQueue() {
        return new Queue(QUEUE_ORDER_DISPATCHED, true);
    }

    @Bean
    public Binding bindingOrderDispatched(Queue orderDispatchedQueue, TopicExchange logiflowExchange) {
        return BindingBuilder.bind(orderDispatchedQueue).to(logiflowExchange).with(ROUTING_KEY_ORDER_DISPATCHED);
    }

    @Bean
    public Queue deliveryStatusQueue() {
        return new Queue(QUEUE_DELIVERY_STATUS, true);
    }

    @Bean
    public Binding bindingDeliveryStatus(Queue deliveryStatusQueue, TopicExchange logiflowExchange) {
        return BindingBuilder.bind(deliveryStatusQueue).to(logiflowExchange).with(ROUTING_KEY_DELIVERY_STATUS);
    }

    @Bean
    public Queue paymentCompletedQueue() {
        return new Queue(QUEUE_PAYMENT_COMPLETED, true);
    }

    @Bean
    public Binding bindingPaymentCompleted(Queue paymentCompletedQueue, TopicExchange logiflowExchange) {
        return BindingBuilder.bind(paymentCompletedQueue).to(logiflowExchange).with(ROUTING_KEY_PAYMENT_COMPLETED);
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
