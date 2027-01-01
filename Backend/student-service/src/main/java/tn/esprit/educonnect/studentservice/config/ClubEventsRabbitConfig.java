package tn.esprit.educonnect.studentservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClubEventsRabbitConfig {

    @Bean
    TopicExchange clubEventsExchange(
            @Value("${educonnect.rabbitmq.club.exchange}") String exchange) {
        return new TopicExchange(exchange, true, false);
    }

    @Bean
    DirectExchange clubEventsDeadLetterExchange(
            @Value("${educonnect.rabbitmq.club.dlx}") String exchange) {
        return new DirectExchange(exchange, true, false);
    }

    @Bean
    Queue studentClubAdhesionsQueue(
            @Value("${educonnect.rabbitmq.club.queue}") String queue,
            @Value("${educonnect.rabbitmq.club.dlx}") String deadLetterExchange,
            @Value("${educonnect.rabbitmq.club.dlq-routing-key}") String deadLetterRoutingKey) {
        return QueueBuilder.durable(queue)
                .deadLetterExchange(deadLetterExchange)
                .deadLetterRoutingKey(deadLetterRoutingKey)
                .build();
    }

    @Bean
    Queue studentClubAdhesionsDeadLetterQueue(
            @Value("${educonnect.rabbitmq.club.dlq}") String queue) {
        return QueueBuilder.durable(queue).build();
    }

    @Bean
    Binding studentClubAdhesionsBinding(
            Queue studentClubAdhesionsQueue,
            TopicExchange clubEventsExchange,
            @Value("${educonnect.rabbitmq.club.routing-key}") String routingKey) {
        return BindingBuilder.bind(studentClubAdhesionsQueue)
                .to(clubEventsExchange)
                .with(routingKey);
    }

    @Bean
    Binding studentClubAdhesionsDeadLetterBinding(
            Queue studentClubAdhesionsDeadLetterQueue,
            DirectExchange clubEventsDeadLetterExchange,
            @Value("${educonnect.rabbitmq.club.dlq-routing-key}") String routingKey) {
        return BindingBuilder.bind(studentClubAdhesionsDeadLetterQueue)
                .to(clubEventsDeadLetterExchange)
                .with(routingKey);
    }
}
