package tn.esprit.educonnect.clubservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    @Bean
    TopicExchange eduConnectExchange(
            @Value("${educonnect.rabbitmq.exchange}") String exchangeName) {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    DirectExchange eduConnectDeadLetterExchange(
            @Value("${educonnect.rabbitmq.dlx}") String deadLetterExchangeName) {
        return new DirectExchange(deadLetterExchangeName, true, false);
    }

    @Bean
    JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    Queue adhesionAcceptedQueue(
            @Value("${educonnect.rabbitmq.adhesion-queue}") String queueName,
            @Value("${educonnect.rabbitmq.dlx}") String deadLetterExchangeName,
            @Value("${educonnect.rabbitmq.adhesion-dlq-routing-key}") String deadLetterRoutingKey) {
        return QueueBuilder.durable(queueName)
                .deadLetterExchange(deadLetterExchangeName)
                .deadLetterRoutingKey(deadLetterRoutingKey)
                .build();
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

    @Bean
    Binding adhesionAcceptedDeadLetterBinding(
            Queue adhesionAcceptedDeadLetterQueue,
            DirectExchange eduConnectDeadLetterExchange,
            @Value("${educonnect.rabbitmq.adhesion-dlq-routing-key}") String deadLetterRoutingKey) {
        return BindingBuilder.bind(adhesionAcceptedDeadLetterQueue)
                .to(eduConnectDeadLetterExchange)
                .with(deadLetterRoutingKey);
    }
}
