package tn.esprit.educonnect.examservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologie RabbitMQ du MS3.
 *
 * <p>Exchange topic durable, queue durable et binding. La queue est destinée
 * au microservice Smart Analytics (MS5). Le nom de l'échange et les routing
 * keys sont configurables pour rester compatibles avec l'infrastructure
 * commune.</p>
 */
@Configuration
@ConditionalOnProperty(
        name = "educonnect.rabbitmq.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class RabbitConfig {

    @Bean
    public TopicExchange educonnectExchange(
            @Value("${educonnect.rabbitmq.exchange:educonnect.exchange}") String exchange
    ) {
        return new TopicExchange(exchange, true, false);
    }

    @Bean
    public Queue resultatPublieQueue(
            @Value("${educonnect.rabbitmq.resultat-publie-queue:analytics.resultat-publie.queue}") String queue
    ) {
        return QueueBuilder.durable(queue).build();
    }

    @Bean
    public Binding resultatPublieBinding(
            Queue resultatPublieQueue,
            TopicExchange educonnectExchange,
            @Value("${educonnect.rabbitmq.resultat-publie-routing-key:resultat.publie}") String routingKey
    ) {
        return BindingBuilder.bind(resultatPublieQueue).to(educonnectExchange).with(routingKey);
    }
}
