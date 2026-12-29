package tn.esprit.educonnect.clubservice.event;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.esprit.educonnect.clubservice.entity.OutboxEvent;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class OutboxEventPublisher {
    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String routingKey;
    private final long confirmTimeoutMs;

    public OutboxEventPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${educonnect.rabbitmq.exchange}") String exchange,
            @Value("${educonnect.rabbitmq.adhesion-routing-key}") String routingKey,
            @Value("${educonnect.rabbitmq.confirm-timeout-ms:5000}") long confirmTimeoutMs) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.routingKey = routingKey;
        this.confirmTimeoutMs = confirmTimeoutMs;
    }

    public void publish(OutboxEvent outboxEvent) {
        AdhesionAcceptedEvent event = new AdhesionAcceptedEvent(
                outboxEvent.getAdhesionId(),
                outboxEvent.getClubId(),
                outboxEvent.getEtudiantId(),
                outboxEvent.getDateAcceptation());
        CorrelationData correlationData = new CorrelationData();

        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, event, correlationData);
            CorrelationData.Confirm confirm =
                    correlationData.getFuture().get(confirmTimeoutMs, TimeUnit.MILLISECONDS);
            if (!confirm.ack()) {
                throw new AmqpException(
                        "RabbitMQ n'a pas confirme l'envoi: " + confirm.reason());
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AmqpException("Envoi RabbitMQ interrompu", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new AmqpException("Confirmation RabbitMQ non recue", exception);
        }
    }
}
