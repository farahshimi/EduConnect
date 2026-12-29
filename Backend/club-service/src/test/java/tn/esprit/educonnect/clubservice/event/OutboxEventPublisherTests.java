package tn.esprit.educonnect.clubservice.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tn.esprit.educonnect.clubservice.entity.OutboxEvent;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;

@ExtendWith(MockitoExtension.class)
class OutboxEventPublisherTests {
    @Mock
    RabbitTemplate rabbitTemplate;

    @Test
    void waitsForBrokerConfirmation() {
        OutboxEventPublisher publisher =
                new OutboxEventPublisher(rabbitTemplate, "educonnect.events",
                        "adhesion.acceptee", 5_000L);
        doAnswer(invocation -> {
            CorrelationData correlationData = invocation.getArgument(3);
            correlationData.getFuture().complete(
                    new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbitTemplate).convertAndSend(
                eq("educonnect.events"),
                eq("adhesion.acceptee"),
                any(AdhesionAcceptedEvent.class),
                any(CorrelationData.class));

        publisher.publish(pendingEvent());
    }

    @Test
    void rejectsNegativeBrokerConfirmation() {
        OutboxEventPublisher publisher =
                new OutboxEventPublisher(rabbitTemplate, "educonnect.events",
                        "adhesion.acceptee", 5_000L);
        doAnswer(invocation -> {
            CorrelationData correlationData = invocation.getArgument(3);
            correlationData.getFuture().complete(
                    new CorrelationData.Confirm(false, "nack"));
            return null;
        }).when(rabbitTemplate).convertAndSend(
                eq("educonnect.events"),
                eq("adhesion.acceptee"),
                any(AdhesionAcceptedEvent.class),
                any(CorrelationData.class));

        assertThrows(AmqpException.class, () -> publisher.publish(pendingEvent()));
    }

    private OutboxEvent pendingEvent() {
        return OutboxEvent.pending(12L, 7L, 99L, LocalDateTime.now());
    }
}
