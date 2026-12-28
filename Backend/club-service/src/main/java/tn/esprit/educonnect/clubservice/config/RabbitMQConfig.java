package tn.esprit.educonnect.clubservice.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    @Bean
    TopicExchange eduConnectExchange(
            @Value("${educonnect.rabbitmq.exchange}") String exchangeName) {
        return new TopicExchange(exchangeName);
    }

    @Bean
    JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    Queue adhesionAcceptedQueue(
            @Value("${educonnect.rabbitmq.adhesion-queue}") String queueName) {
        return QueueBuilder.durable(queueName).build();
    }

    @Bean
    Queue adhesionAcceptedDeadLetterQueue(
            @Value("${educonnect.rabbitmq.adhesion-dlq}") String dlqName) {
        return QueueBuilder.durable(dlqName).build();
    }

    @Bean
    Binding adhesionAcceptedBinding(
            Queue adhesionAcceptedQueue,
            TopicExchange eduConnectExchange,
            @Value("${educonnect.rabbitmq.adhesion-routing-key}") String routingKey) {
        return BindingBuilder.bind(adhesionAcceptedQueue)
                .to(eduConnectExchange)
                .with(routingKey);
    }
}
